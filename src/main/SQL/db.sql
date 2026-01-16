create database mini_dish_db;

create user mini_dish_db_manager with password 'mini_dish';

GRANT CONNECT, CREATE ON DATABASE mini_dish_db TO mini_dish_db_manager;