create database if not exists shop_analysis
    default character set utf8mb4
    default collate utf8mb4_unicode_ci;

use shop_analysis;

create table if not exists customers (
    id bigint not null,
    age int,
    gender varchar(255),
    location varchar(255),
    subscription_status varchar(255),
    primary key (id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists products (
    id bigint not null auto_increment,
    name varchar(255),
    category varchar(255),
    size varchar(255),
    color varchar(255),
    price double,
    primary key (id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists orders (
    id bigint not null auto_increment,
    customer_id bigint,
    product_id bigint,
    season varchar(255),
    purchase_amount double,
    payment_method varchar(255),
    shipping_type varchar(255),
    discount_applied bit,
    promo_code_used bit,
    previous_purchases int,
    purchase_frequency varchar(255),
    review_rating double,
    primary key (id),
    index idx_orders_customer_id (customer_id),
    index idx_orders_product_id (product_id),
    constraint fk_orders_customer foreign key (customer_id) references customers (id),
    constraint fk_orders_product foreign key (product_id) references products (id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists shopping_behavior (
    id bigint not null auto_increment,
    customer_id bigint,
    age int,
    gender varchar(255),
    item_purchased varchar(255),
    category varchar(255),
    purchase_amount double,
    location varchar(255),
    size varchar(255),
    color varchar(255),
    season varchar(255),
    review_rating double,
    subscription_status varchar(255),
    shipping_type varchar(255),
    discount_applied bit,
    promo_code_used bit,
    previous_purchases int,
    payment_method varchar(255),
    purchase_frequency varchar(255),
    primary key (id),
    index idx_behavior_customer_id (customer_id),
    index idx_behavior_category (category),
    index idx_behavior_season (season),
    index idx_behavior_payment_method (payment_method)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;
