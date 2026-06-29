package com.example.yxtyg.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** Reminder audit record created when a development admin nudges a product manager. */
@Data
@TableName("reminder_record")
public class ReminderRecord {
    private Long id;
    private Long demandId;
    private Long productManagerId;
    private String productManagerName;
    private String operatorName;
    private String message;
    private LocalDateTime createdAt;
}
