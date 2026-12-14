CREATE SEQUENCE organizador_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE evento_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE sequence_participante START WITH 1 INCREMENT BY 1;

CREATE TABLE organizador (
    id BIGINT NOT NULL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE evento (
    id BIGINT NOT NULL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL UNIQUE,
    descripcion VARCHAR(500) NOT NULL,
    organizador_id BIGINT NULL,
    tipo VARCHAR(50) NOT NULL,
    fecha_inicio TIMESTAMP NULL,
    fecha_fin TIMESTAMP NULL,
    CONSTRAINT fk_evento_organizador FOREIGN KEY (organizador_id) REFERENCES organizador(id)
);

CREATE TABLE participante (
    id BIGINT NOT NULL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    usuario VARCHAR(15) NOT NULL UNIQUE,
    contrasenia VARCHAR(255) NOT NULL,
    evento_id BIGINT NOT NULL,
    CONSTRAINT fk_participante_evento FOREIGN KEY (evento_id) REFERENCES evento(id)
);
