SET NAMES utf8mb4;
USE eventos_gamer;

ALTER TABLE cuentas
    DROP CHECK cuentas_chk_1,
    ADD CONSTRAINT ck_cuentas_rol CHECK (rol IN ('JUGADOR','ORGANIZADOR','EMPRESA')),
    ADD COLUMN nombre VARCHAR(100) NOT NULL DEFAULT 'Participante',
    ADD COLUMN juegos VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN avatar VARCHAR(30) NOT NULL DEFAULT 'marca.svg',
    ADD COLUMN notificaciones BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE eventos ADD COLUMN servicios VARCHAR(400) NOT NULL DEFAULT 'Consultar con la organización',
    ADD COLUMN expositores VARCHAR(400) NOT NULL DEFAULT 'Por confirmar';

ALTER TABLE avisos MODIFY id BIGINT NOT NULL AUTO_INCREMENT,
    ADD COLUMN propietario VARCHAR(160),
    ADD COLUMN seccion VARCHAR(20) NOT NULL DEFAULT 'INICIO',
    ADD COLUMN evento_id BIGINT,
    ADD CONSTRAINT fk_aviso_cuenta FOREIGN KEY (propietario) REFERENCES cuentas(correo),
    ADD CONSTRAINT fk_aviso_evento FOREIGN KEY (evento_id) REFERENCES eventos(id),
    ADD CONSTRAINT ck_aviso_seccion CHECK (seccion IN ('INICIO','CATALOGO','EVENTO'));

UPDATE eventos SET fecha = DATE_ADD(CURRENT_DATE, INTERVAL id DAY) WHERE fecha < CURRENT_DATE AND id <= 6;
