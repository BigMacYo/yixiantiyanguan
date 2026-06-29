/* global Vue, axios, echarts */
new Vue({
  el: '#app',
  data: function () {
    return {
      loading: false,
      activeTab: 'dashboard',
      currentUser: JSON.parse(localStorage.getItem('yxtyg-user') || 'null'),
      loginForm: { username: 'dev', password: 'dev123' },
      summary: {},
      demands: [],
      users: [],
      reminders: [],
      filters: { status: '', productManagerName: '', businessSystem: '' },
      demandDialogVisible: false,
      demandForm: {},
      finalDialogVisible: false,
      finalForm: {},
      userDialogVisible: false,
      userForm: {},
      statusChart: null
    };
  },
  computed: {
    isAdmin: function () {
      return this.currentUser && ['DEV_ADMIN', 'SYS_ADMIN'].indexOf(this.currentUser.role) >= 0;
    },
    productManagers: function () {
      return this.users.filter(function (user) {
        return user.role === 'PRODUCT_MANAGER' && user.enabled;
      });
    },
    pageTitle: function () {
      var titles = {
        dashboard: '数据看板',
        demands: '需求管理',
        reminders: '催办记录',
        users: '用户权限'
      };
      return titles[this.activeTab] || '一线体验官';
    }
  },
  watch: {
    activeTab: function (value) {
      if (value === 'dashboard') {
        this.loadDashboard();
      }
      if (value === 'reminders') {
        this.loadReminders();
      }
      if (value === 'users') {
        this.loadUsers();
      }
    }
  },
  mounted: function () {
    if (this.currentUser) {
      this.bootstrap();
    }
  },
  methods: {
    headers: function () {
      if (!this.currentUser) return {};
      return {
        'X-User-Id': this.currentUser.userId,
        'X-Role': this.currentUser.role
      };
    },
    request: function (config) {
      var merged = Object.assign({}, config, {
        headers: Object.assign({}, config.headers || {}, this.headers())
      });
      return axios(merged).then(function (response) {
        var body = response.data;
        if (!body || body.success !== true) {
          throw new Error(body && body.message ? body.message : '接口调用失败');
        }
        return body.data;
      });
    },
    bootstrap: function () {
      this.loadUsers();
      this.loadDashboard();
      this.loadDemands();
      this.loadReminders();
    },
    login: function () {
      var vm = this;
      this.loading = true;
      axios.post('/api/auth/login', this.loginForm)
        .then(function (response) {
          var body = response.data;
          if (!body.success) throw new Error(body.message);
          vm.currentUser = body.data;
          localStorage.setItem('yxtyg-user', JSON.stringify(body.data));
          vm.$message.success('登录成功');
          vm.bootstrap();
        })
        .catch(this.showError)
        .finally(function () {
          vm.loading = false;
        });
    },
    quickLogin: function (username, password) {
      this.loginForm.username = username;
      this.loginForm.password = password;
      this.login();
    },
    logout: function () {
      localStorage.removeItem('yxtyg-user');
      this.currentUser = null;
      this.activeTab = 'dashboard';
    },
    loadDashboard: function () {
      var vm = this;
      if (!this.currentUser) return;
      this.request({ method: 'get', url: '/api/dashboard/summary' })
        .then(function (data) {
          vm.summary = data || {};
          vm.renderStatusChart();
        })
        .catch(this.showError);
    },
    loadDemands: function () {
      var vm = this;
      this.request({ method: 'get', url: '/api/demands', params: this.filters })
        .then(function (data) {
          vm.demands = data || [];
        })
        .catch(this.showError);
    },
    loadUsers: function () {
      var vm = this;
      this.request({ method: 'get', url: '/api/users' })
        .then(function (data) {
          vm.users = data || [];
        })
        .catch(this.showError);
    },
    loadReminders: function () {
      var vm = this;
      this.request({ method: 'get', url: '/api/demands/reminders' })
        .then(function (data) {
          vm.reminders = data || [];
        })
        .catch(this.showError);
    },
    renderStatusChart: function () {
      var vm = this;
      this.$nextTick(function () {
        var el = document.getElementById('statusChart');
        if (!el) return;
        if (!vm.statusChart) {
          vm.statusChart = echarts.init(el);
          window.addEventListener('resize', function () {
            vm.statusChart.resize();
          });
        }
        var items = [
          { name: '待填写', value: vm.summary.pendingCount || 0, itemStyle: { color: '#c2410c' } },
          { name: '已填写', value: vm.summary.filledCount || 0, itemStyle: { color: '#2563eb' } },
          { name: '已核定', value: vm.summary.approvedCount || 0, itemStyle: { color: '#15803d' } }
        ];
        vm.statusChart.setOption({
          tooltip: { trigger: 'item' },
          legend: { bottom: 0 },
          series: [{
            type: 'pie',
            radius: ['42%', '68%'],
            center: ['50%', '44%'],
            data: items,
            label: { formatter: '{b}: {c}' }
          }]
        });
      });
    },
    openDemandDialog: function (row) {
      if (row) {
        this.demandForm = {
          id: row.id,
          requirementName: row.requirementName,
          requirementDescription: row.requirementDescription,
          productManagerId: row.productManagerId,
          businessSystem: row.businessSystem,
          initialWorkload: row.initialWorkload
        };
      } else {
        this.demandForm = {
          requirementName: '',
          requirementDescription: '',
          productManagerId: this.productManagers[0] ? this.productManagers[0].id : null,
          businessSystem: '',
          initialWorkload: 1
        };
      }
      this.demandDialogVisible = true;
    },
    saveDemand: function () {
      var vm = this;
      var method = this.demandForm.id ? 'put' : 'post';
      var url = this.demandForm.id ? '/api/demands/' + this.demandForm.id : '/api/demands';
      this.request({ method: method, url: url, data: this.demandForm })
        .then(function () {
          vm.$message.success('保存成功');
          vm.demandDialogVisible = false;
          vm.loadDemands();
          vm.loadDashboard();
        })
        .catch(this.showError);
    },
    openFinalDialog: function (row) {
      this.finalForm = {
        id: row.id,
        requirementName: row.requirementName,
        finalWorkload: row.finalWorkload == null ? row.initialWorkload : row.finalWorkload
      };
      this.finalDialogVisible = true;
    },
    submitFinal: function () {
      var vm = this;
      this.request({
        method: 'post',
        url: '/api/demands/' + this.finalForm.id + '/final',
        data: { finalWorkload: this.finalForm.finalWorkload }
      }).then(function () {
        vm.$message.success('已提交最终核定工作量');
        vm.finalDialogVisible = false;
        vm.loadDemands();
        vm.loadDashboard();
      }).catch(this.showError);
    },
    approve: function (row) {
      var vm = this;
      this.request({ method: 'post', url: '/api/demands/' + row.id + '/approve' })
        .then(function () {
          vm.$message.success('已核定');
          vm.loadDemands();
          vm.loadDashboard();
        })
        .catch(this.showError);
    },
    remind: function (row) {
      var vm = this;
      this.request({ method: 'post', url: '/api/demands/' + row.id + '/remind' })
        .then(function () {
          vm.$message.success('催办记录已生成');
          vm.loadDemands();
          vm.loadReminders();
        })
        .catch(this.showError);
    },
    openUserDialog: function (row) {
      this.userForm = row ? Object.assign({}, row) : {
        username: '',
        password: '123456',
        displayName: '',
        role: 'PRODUCT_MANAGER',
        enabled: true
      };
      this.userDialogVisible = true;
    },
    saveUser: function () {
      var vm = this;
      var method = this.userForm.id ? 'put' : 'post';
      var url = this.userForm.id ? '/api/users/' + this.userForm.id : '/api/users';
      this.request({ method: method, url: url, data: this.userForm })
        .then(function () {
          vm.$message.success('用户已保存');
          vm.userDialogVisible = false;
          vm.loadUsers();
        })
        .catch(this.showError);
    },
    toggleUser: function (row) {
      this.request({
        method: 'put',
        url: '/api/users/' + row.id + '/enabled',
        params: { enabled: row.enabled }
      }).then(function () {
        // Element switch already changed local state.
      }).catch(this.showError);
    },
    downloadTemplate: function () {
      this.download('/api/demands/template', '需求导入模板.xlsx');
    },
    exportExcel: function () {
      this.download('/api/demands/export', '核算结果.xlsx');
    },
    download: function (url, filename) {
      var vm = this;
      axios.get(url, { headers: this.headers(), responseType: 'blob' })
        .then(function (response) {
          var blobUrl = URL.createObjectURL(response.data);
          var link = document.createElement('a');
          link.href = blobUrl;
          link.download = filename;
          document.body.appendChild(link);
          link.click();
          document.body.removeChild(link);
          URL.revokeObjectURL(blobUrl);
        })
        .catch(function (error) {
          vm.showError(error);
        });
    },
    importExcel: function (options) {
      var vm = this;
      var form = new FormData();
      form.append('file', options.file);
      axios.post('/api/demands/import', form, {
        headers: Object.assign({ 'Content-Type': 'multipart/form-data' }, this.headers())
      }).then(function (response) {
        var body = response.data;
        if (!body.success) throw new Error(body.message);
        if (body.data.errors && body.data.errors.length) {
          vm.$alert(body.data.errors.join('\n'), '导入校验失败', { type: 'warning' });
        } else {
          vm.$message.success('导入成功：' + body.data.importedCount + ' 条');
          vm.loadDemands();
          vm.loadDashboard();
        }
      }).catch(this.showError);
    },
    roleLabel: function (role) {
      return {
        PRODUCT_MANAGER: '产品经理',
        DEV_ADMIN: '开发管理员',
        SYS_ADMIN: '系统管理员'
      }[role] || role;
    },
    statusLabel: function (status) {
      return {
        PENDING: '待填写',
        FILLED: '已填写',
        APPROVED: '已核定'
      }[status] || status;
    },
    statusType: function (status) {
      return {
        PENDING: 'warning',
        FILLED: '',
        APPROVED: 'success'
      }[status] || 'info';
    },
    money: function (value) {
      return Number(value || 0).toFixed(2);
    },
    showError: function (error) {
      var message = error && error.message ? error.message : '操作失败';
      this.$message.error(message);
    }
  }
});
