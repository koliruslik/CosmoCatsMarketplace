--liquibase formatted sql
--changeset cosmocats:003
INSERT INTO category (category_name) VALUES ('Food'), ('Toys'), ('Spaceships');
