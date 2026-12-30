-- psql -v owner=... ; one demo dataset per empty salon
\set ON_ERROR_STOP on
begin;
select id as actor,salon_id as tenant from accounts where mobile=:'owner' and salon_id is not null \gset
select id from salons where id=:tenant for update;
insert into staff(salon_id,full_name,mobile_number,joining_date,specialization)
select :tenant,'Sample Stylist','0000000010',current_date,'Hair' where not exists(select from staff where salon_id=:tenant);
insert into customers(salon_id,name,mobile)
select :tenant,'Sample Client','0000000011' where not exists(select from customers where salon_id=:tenant);
insert into services(salon_id,name,price)
select :tenant,'Hair styling',500 where not exists(select from services where salon_id=:tenant);
with product as (insert into products(salon_id,name,price,stock)
select :tenant,'Conditioner',250,8 where not exists(select from products where salon_id=:tenant) returning id)
insert into inventory(salon_id,product_id,quantity,reason,movement_type,reference_type,reference_id,created_by) select :tenant,id,8,'Demo opening stock','ADJUSTMENT','PRODUCT',id,:actor from product;
commit;
