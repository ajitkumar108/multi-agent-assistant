create table if not exists products (
  id int primary key, name varchar(100), category varchar(50), price decimal(10,2));
create table if not exists sales (
  id int primary key, product_id int, quantity int, amount decimal(12,2), sale_date date);
