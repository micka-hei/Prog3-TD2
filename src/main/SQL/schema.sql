create type dish_type as enum(
    'START',
    'MAIN',
    'DESSERT'
);

create type category as enum(
    'VEGETABLE',
    'ANIMAL',
    'MARINE',
    'DAIRY',
    'OTHER'
);

create table Dish (
    id int,
    name varchar(255),
    dish_type dish_type_enum not null
);

create table Ingredient (
    id int,
    name varchar(255),
    price numeric(10,2),
    category_enum not null
    constraint fk_dish foreign key (Id_Dish) references Dish(id)
);

alter table Ingredient
add required_quantity int;

update Ingredient
set required_quantity =
    case
        when name ='Laitue' then 1
        when name = "Tomate" then 2
        when name = "Poulet" then 0.5
        when name = "Chocolat" then null
        when name = "Beurre" then null
        else null
    end;

