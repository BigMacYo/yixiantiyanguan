.PHONY: test backend frontend install-web

test:
	cd yxtyg-admin && mvn test

backend:
	cd yxtyg-admin && mvn spring-boot:run

install-web:
	cd yxtyg-web && npm install

frontend:
	cd yxtyg-web && npm run serve
