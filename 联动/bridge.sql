CREATE TABLE IF NOT EXISTS erp_import (
 source_key varchar(191) COLLATE utf8mb4_bin PRIMARY KEY,
 book_id varchar(45) NOT NULL, voucher_id varchar(45) NOT NULL UNIQUE,
 snapshot text NOT NULL, created_at timestamp default current_timestamp
);
create table if not exists erp_import_config(id int primary key,book_id varchar(45) not null);
INSERT INTO jbx_userinfo(id,username,password,decipherable,display_name,status,is_locked,book_id)
SELECT 'erp-bridge','erp-local-service',uuid(),'','ERPNext 同步',0,1,book_id FROM erp_import_config WHERE id=1 AND NOT EXISTS(SELECT 1 FROM jbx_userinfo WHERE id='erp-bridge');
UPDATE jbx_voucher v JOIN erp_import e ON e.voucher_id=v.id SET v.created_by='erp-bridge' WHERE v.created_by IS NULL;
