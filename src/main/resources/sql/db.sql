IF DB_ID('PersonDB') IS NULL
    CREATE DATABASE PersonDB
GO

USE PersonDB
GO

IF OBJECT_ID('person', 'U') IS NULL
CREATE TABLE person (
    person_id INT IDENTITY(1,1) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    document VARCHAR(15) NOT NULL UNIQUE,
    phone_number VARCHAR(15),
    address VARCHAR(100),
    status INT NOT NULL DEFAULT 1 CHECK (status IN (0,1))  -- 1 activo, 0 inactivo
)
GO
