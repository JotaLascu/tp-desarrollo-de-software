-- Esquema físico PostgreSQL 16 - Sistema Capit@l Humano
-- Ejecutar sobre la base vacía: capital_humano

CREATE EXTENSION IF NOT EXISTS unaccent;

-- Limpieza en orden inverso de dependencias
DROP TABLE IF EXISTS resultado_factor CASCADE;
DROP TABLE IF EXISTS resultado_competencia CASCADE;
DROP TABLE IF EXISTS resultado CASCADE;
DROP TABLE IF EXISTS respuesta_candidato CASCADE;
DROP TABLE IF EXISTS pregunta_seleccionada CASCADE;
DROP TABLE IF EXISTS bloque_cuestionario CASCADE;
DROP TABLE IF EXISTS cuestionario CASCADE;
DROP TABLE IF EXISTS candidato CASCADE;
DROP TABLE IF EXISTS evaluacion CASCADE;
DROP TABLE IF EXISTS ponderacion_pregunta CASCADE;
DROP TABLE IF EXISTS pregunta CASCADE;
DROP TABLE IF EXISTS item_opcion CASCADE;
DROP TABLE IF EXISTS opcion_respuesta CASCADE;
DROP TABLE IF EXISTS factor CASCADE;
DROP TABLE IF EXISTS puesto_competencia CASCADE;
DROP TABLE IF EXISTS competencia CASCADE;
DROP TABLE IF EXISTS puesto CASCADE;
DROP TABLE IF EXISTS auditoria CASCADE;
DROP TABLE IF EXISTS consultor CASCADE;
DROP TABLE IF EXISTS empresa CASCADE;

-- 1. Empresa
CREATE TABLE empresa (
    id_empresa      BIGINT GENERATED ALWAYS AS IDENTITY,
    nombre          VARCHAR(150) NOT NULL,
    descripcion     TEXT,
    activo          BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_empresa PRIMARY KEY (id_empresa),
    CONSTRAINT uq_empresa_nombre UNIQUE (nombre) -- SUPUESTO: nombre de empresa único
);
COMMENT ON TABLE empresa IS 'Empresas clientes que solicitan puestos de evaluación.';

-- 2. Consultor (especialización de Usuario LDAP)
CREATE TABLE consultor (
    id_usuario      VARCHAR(100) NOT NULL,
    legajo          VARCHAR(50) NOT NULL,
    nombre          VARCHAR(100) NOT NULL,
    apellido        VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    telefono        VARCHAR(50),
    activo          BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_consultor PRIMARY KEY (id_usuario),
    CONSTRAINT uq_consultor_legajo UNIQUE (legajo),
    CONSTRAINT uq_consultor_email UNIQUE (email) -- SUPUESTO: email de consultor único
);
COMMENT ON TABLE consultor IS 'Consultores autenticados vía LDAP (especialización de Usuario).';

-- 3. Auditoria
CREATE TABLE auditoria (
    id_auditoria    BIGINT GENERATED ALWAYS AS IDENTITY,
    id_usuario      VARCHAR(100) NOT NULL,
    accion          VARCHAR(100) NOT NULL,
    entidad         VARCHAR(100) NOT NULL,
    entidad_id      VARCHAR(100) NOT NULL, -- SUPUESTO: soporta PKs numéricas o códigos alfanuméricos
    fecha_hora      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    detalle         TEXT,
    CONSTRAINT pk_auditoria PRIMARY KEY (id_auditoria),
    CONSTRAINT fk_auditoria_consultor FOREIGN KEY (id_usuario)
        REFERENCES consultor (id_usuario)
);
CREATE INDEX idx_auditoria_id_usuario ON auditoria (id_usuario);
COMMENT ON TABLE auditoria IS 'Registro de acciones realizadas por usuarios/consultores en el sistema.';

-- 4. Puesto
CREATE TABLE puesto (
    codigo          VARCHAR(50) NOT NULL,
    id_empresa      BIGINT NOT NULL,
    nombre          VARCHAR(150) NOT NULL,
    descripcion     TEXT,
    activo          BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_puesto PRIMARY KEY (codigo),
    CONSTRAINT uq_puesto_nombre UNIQUE (nombre),
    CONSTRAINT fk_puesto_empresa FOREIGN KEY (id_empresa)
        REFERENCES empresa (id_empresa)
);
CREATE INDEX idx_puesto_id_empresa ON puesto (id_empresa);
COMMENT ON TABLE puesto IS 'Puestos solicitados por una empresa para ser evaluados.';

-- 5. Competencia
CREATE TABLE competencia (
    codigo          VARCHAR(50) NOT NULL,
    nombre          VARCHAR(150) NOT NULL,
    descripcion     TEXT,
    activo          BOOLEAN NOT NULL DEFAULT TRUE,
    tipo_competencia VARCHAR(20) NOT NULL DEFAULT 'TECNICA', -- discriminador de la jerarquía (SINGLE_TABLE)
    tecnologia      VARCHAR(150),   -- solo CompetenciaTecnica
    comportamiento  VARCHAR(255),   -- solo CompetenciaActitudinal
    CONSTRAINT chk_competencia_tipo CHECK (tipo_competencia IN ('TECNICA', 'ACTITUDINAL')),
    CONSTRAINT pk_competencia PRIMARY KEY (codigo),
    CONSTRAINT uq_competencia_nombre UNIQUE (nombre)
);
COMMENT ON TABLE competencia IS 'Competencias evaluables asociadas a puestos.';

-- 6. Puesto_Competencia (relación requiere)
CREATE TABLE puesto_competencia (
    codigo_puesto       VARCHAR(50) NOT NULL,
    codigo_competencia  VARCHAR(50) NOT NULL,
    puntaje_minimo      DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_puesto_competencia PRIMARY KEY (codigo_puesto, codigo_competencia),
    CONSTRAINT fk_puesto_comp_puesto FOREIGN KEY (codigo_puesto)
        REFERENCES puesto (codigo),
    CONSTRAINT fk_puesto_comp_competencia FOREIGN KEY (codigo_competencia)
        REFERENCES competencia (codigo),
    CONSTRAINT chk_puesto_comp_puntaje_minimo CHECK (puntaje_minimo >= 0 AND puntaje_minimo <= 10)
);
CREATE INDEX idx_puesto_competencia_codigo_puesto ON puesto_competencia (codigo_puesto);
CREATE INDEX idx_puesto_competencia_codigo_competencia ON puesto_competencia (codigo_competencia);
COMMENT ON TABLE puesto_competencia IS 'Competencias requeridas por puesto y su puntaje mínimo de aprobación (0 a 10).';

-- 7. Factor
CREATE TABLE factor (
    codigo              VARCHAR(50) NOT NULL,
    codigo_competencia  VARCHAR(50) NOT NULL,
    nombre              VARCHAR(150) NOT NULL,
    descripcion         TEXT,
    numero_orden        INTEGER NOT NULL,
    activo              BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_factor PRIMARY KEY (codigo),
    CONSTRAINT uq_factor_nombre UNIQUE (nombre),
    CONSTRAINT uq_factor_competencia_orden UNIQUE (codigo_competencia, numero_orden),
    CONSTRAINT fk_factor_competencia FOREIGN KEY (codigo_competencia)
        REFERENCES competencia (codigo),
    CONSTRAINT chk_factor_numero_orden CHECK (numero_orden > 0) -- SUPUESTO: orden positivo
);
CREATE INDEX idx_factor_codigo_competencia ON factor (codigo_competencia);
COMMENT ON TABLE factor IS 'Factores en los que se divide cada competencia.';

-- 8. Opcion_Respuesta
CREATE TABLE opcion_respuesta (
    id_opcion_respuesta BIGINT GENERATED ALWAYS AS IDENTITY,
    nombre              VARCHAR(150) NOT NULL,
    descripcion         TEXT,
    activo              BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_opcion_respuesta PRIMARY KEY (id_opcion_respuesta),
    CONSTRAINT uq_opcion_respuesta_nombre UNIQUE (nombre)
);
COMMENT ON TABLE opcion_respuesta IS 'Escalas o conjuntos de opciones de respuesta reutilizables por preguntas.';

-- 9. Item_Opcion
CREATE TABLE item_opcion (
    id_item_opcion      BIGINT GENERATED ALWAYS AS IDENTITY,
    id_opcion_respuesta BIGINT NOT NULL,
    descripcion         VARCHAR(255) NOT NULL,
    orden               INTEGER NOT NULL,
    CONSTRAINT pk_item_opcion PRIMARY KEY (id_item_opcion),
    CONSTRAINT uq_item_opcion_desc_por_opcion UNIQUE (id_opcion_respuesta, descripcion),
    CONSTRAINT uq_item_opcion_orden_por_opcion UNIQUE (id_opcion_respuesta, orden),
    CONSTRAINT fk_item_opcion_opcion_respuesta FOREIGN KEY (id_opcion_respuesta)
        REFERENCES opcion_respuesta (id_opcion_respuesta),
    CONSTRAINT chk_item_opcion_orden CHECK (orden > 0) -- SUPUESTO: orden positivo
);
CREATE INDEX idx_item_opcion_id_opcion_respuesta ON item_opcion (id_opcion_respuesta);
COMMENT ON TABLE item_opcion IS 'Ítems individuales que componen una opción de respuesta (mínimo 2 por opción en dominio).';

-- 10. Pregunta
CREATE TABLE pregunta (
    id_pregunta         BIGINT GENERATED ALWAYS AS IDENTITY,
    codigo_factor       VARCHAR(50) NOT NULL,
    id_opcion_respuesta BIGINT NOT NULL,
    nombre              VARCHAR(150) NOT NULL,
    enunciado           TEXT NOT NULL,
    descripcion         TEXT,
    activo              BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_pregunta PRIMARY KEY (id_pregunta),
    CONSTRAINT uq_pregunta_nombre_por_factor UNIQUE (codigo_factor, nombre),
    CONSTRAINT uq_pregunta_enunciado_por_factor UNIQUE (codigo_factor, enunciado),
    CONSTRAINT fk_pregunta_factor FOREIGN KEY (codigo_factor)
        REFERENCES factor (codigo),
    CONSTRAINT fk_pregunta_opcion_respuesta FOREIGN KEY (id_opcion_respuesta)
        REFERENCES opcion_respuesta (id_opcion_respuesta)
);
CREATE INDEX idx_pregunta_codigo_factor ON pregunta (codigo_factor);
CREATE INDEX idx_pregunta_id_opcion_respuesta ON pregunta (id_opcion_respuesta);
COMMENT ON TABLE pregunta IS 'Preguntas agrupadas por factor y vinculadas a una opción de respuesta.';

-- 11. Ponderacion_Pregunta
CREATE TABLE ponderacion_pregunta (
    id_pregunta     BIGINT NOT NULL,
    id_item_opcion  BIGINT NOT NULL,
    ponderacion     DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_ponderacion_pregunta PRIMARY KEY (id_pregunta, id_item_opcion),
    CONSTRAINT fk_ponderacion_preg_pregunta FOREIGN KEY (id_pregunta)
        REFERENCES pregunta (id_pregunta),
    CONSTRAINT fk_ponderacion_preg_item_opcion FOREIGN KEY (id_item_opcion)
        REFERENCES item_opcion (id_item_opcion),
    CONSTRAINT chk_ponderacion_preg_valor CHECK (ponderacion >= 0)
);
CREATE INDEX idx_ponderacion_pregunta_id_pregunta ON ponderacion_pregunta (id_pregunta);
CREATE INDEX idx_ponderacion_pregunta_id_item_opcion ON ponderacion_pregunta (id_item_opcion);
COMMENT ON TABLE ponderacion_pregunta IS 'Ponderación de cada ítem de opción para una pregunta. La suma = 10 y la pertenencia del ítem a la opción de la pregunta se validan en la aplicación.';

-- 12. Evaluacion
CREATE TABLE evaluacion (
    id_evaluacion       BIGINT GENERATED ALWAYS AS IDENTITY,
    codigo_puesto       VARCHAR(50) NOT NULL,
    id_usuario_consultor VARCHAR(100) NOT NULL,
    fecha_creacion      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_evaluacion PRIMARY KEY (id_evaluacion),
    CONSTRAINT fk_evaluacion_puesto FOREIGN KEY (codigo_puesto)
        REFERENCES puesto (codigo),
    CONSTRAINT fk_evaluacion_consultor FOREIGN KEY (id_usuario_consultor)
        REFERENCES consultor (id_usuario)
);
CREATE INDEX idx_evaluacion_codigo_puesto ON evaluacion (codigo_puesto);
CREATE INDEX idx_evaluacion_id_usuario_consultor ON evaluacion (id_usuario_consultor);
COMMENT ON TABLE evaluacion IS 'Instancias de evaluación gestionadas por un consultor para un puesto.';

-- 13. Candidato
CREATE TABLE candidato (
    nro_candidato   INTEGER NOT NULL,
    nombre          VARCHAR(100) NOT NULL,
    apellido        VARCHAR(100) NOT NULL,
    tipo_documento  VARCHAR(5) NOT NULL,
    nro_documento   VARCHAR(30) NOT NULL,
    fecha_nacimiento DATE NOT NULL,
    genero          VARCHAR(1) NOT NULL,
    nacionalidad    VARCHAR(80) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    escolaridad     VARCHAR(120),
    eliminado       BOOLEAN DEFAULT FALSE,
    CONSTRAINT pk_candidato PRIMARY KEY (nro_candidato),
    CONSTRAINT uq_candidato_documento UNIQUE (tipo_documento, nro_documento),
    CONSTRAINT chk_candidato_tipo_documento CHECK (tipo_documento IN ('DNI', 'LE', 'LC', 'PP')),
    CONSTRAINT chk_candidato_genero CHECK (genero IN ('H', 'M'))
);
COMMENT ON TABLE candidato IS 'Candidatos evaluados (no son usuarios del sistema; baja lógica con eliminado).';

-- 14. Cuestionario
CREATE TABLE cuestionario (
    id_cuestionario     BIGINT GENERATED ALWAYS AS IDENTITY,
    id_evaluacion       BIGINT NOT NULL,
    nro_candidato      INTEGER NOT NULL,
    clave_acceso        VARCHAR(8) NOT NULL,
    fecha_inicio        TIMESTAMPTZ,
    fecha_fin           TIMESTAMPTZ,
    tiempo_maximo       INTEGER,
    cantidad_accesos    INTEGER NOT NULL DEFAULT 0,
    ultimo_ingreso      TIMESTAMPTZ,
    estado              VARCHAR(20) NOT NULL,
    fecha_estado        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_cuestionario PRIMARY KEY (id_cuestionario),
    CONSTRAINT uq_cuestionario_clave_acceso UNIQUE (clave_acceso),
    CONSTRAINT fk_cuestionario_evaluacion FOREIGN KEY (id_evaluacion)
        REFERENCES evaluacion (id_evaluacion),
    CONSTRAINT fk_cuestionario_candidato FOREIGN KEY (nro_candidato)
        REFERENCES candidato (nro_candidato),
    CONSTRAINT chk_cuestionario_clave_acceso CHECK (clave_acceso ~ '^[A-Za-z0-9]{8}$'),
    CONSTRAINT chk_cuestionario_cantidad_accesos CHECK (cantidad_accesos >= 0),
    CONSTRAINT chk_cuestionario_tiempo_maximo CHECK (tiempo_maximo IS NULL OR tiempo_maximo > 0), -- SUPUESTO: minutos/segundos positivos si se informa
    CONSTRAINT chk_cuestionario_estado CHECK (estado IN ('ACTIVO', 'EN_PROCESO', 'COMPLETO', 'INCOMPLETO', 'SIN_CONTESTAR'))
);
CREATE INDEX idx_cuestionario_id_evaluacion ON cuestionario (id_evaluacion);
CREATE INDEX idx_cuestionario_nro_candidato ON cuestionario (nro_candidato);
CREATE UNIQUE INDEX uq_cuestionario_candidato_activo_o_en_proceso
    ON cuestionario (nro_candidato)
    WHERE estado IN ('ACTIVO', 'EN_PROCESO');
COMMENT ON TABLE cuestionario IS 'Cuestionarios generados por evaluación y asignados a un candidato.';

-- 15. Bloque_Cuestionario
CREATE TABLE bloque_cuestionario (
    id_bloque       BIGINT GENERATED ALWAYS AS IDENTITY,
    id_cuestionario BIGINT NOT NULL,
    numero          INTEGER NOT NULL,
    completado      BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_bloque_cuestionario PRIMARY KEY (id_bloque),
    CONSTRAINT uq_bloque_cuestionario_numero UNIQUE (id_cuestionario, numero),
    CONSTRAINT fk_bloque_cuestionario_cuestionario FOREIGN KEY (id_cuestionario)
        REFERENCES cuestionario (id_cuestionario),
    CONSTRAINT chk_bloque_cuestionario_numero CHECK (numero > 0) -- SUPUESTO: numeración de bloques desde 1
);
CREATE INDEX idx_bloque_cuestionario_id_cuestionario ON bloque_cuestionario (id_cuestionario);
COMMENT ON TABLE bloque_cuestionario IS 'Bloques en los que se organiza un cuestionario.';

-- 16. Pregunta_Seleccionada
CREATE TABLE pregunta_seleccionada (
    id_pregunta_seleccionada    BIGINT GENERATED ALWAYS AS IDENTITY,
    id_bloque                   BIGINT NOT NULL,
    id_cuestionario             BIGINT NOT NULL, -- SUPUESTO: columna denormalizada para garantizar unicidad de pregunta por cuestionario
    id_pregunta                 BIGINT NOT NULL,
    orden                       INTEGER NOT NULL,
    CONSTRAINT pk_pregunta_seleccionada PRIMARY KEY (id_pregunta_seleccionada),
    CONSTRAINT uq_preg_sel_cuestionario_pregunta UNIQUE (id_cuestionario, id_pregunta),
    CONSTRAINT uq_preg_sel_bloque_orden UNIQUE (id_bloque, orden), -- SUPUESTO: orden único dentro del bloque
    CONSTRAINT fk_preg_sel_bloque FOREIGN KEY (id_bloque)
        REFERENCES bloque_cuestionario (id_bloque),
    CONSTRAINT fk_preg_sel_cuestionario FOREIGN KEY (id_cuestionario)
        REFERENCES cuestionario (id_cuestionario),
    CONSTRAINT fk_preg_sel_pregunta FOREIGN KEY (id_pregunta)
        REFERENCES pregunta (id_pregunta),
    CONSTRAINT chk_preg_sel_orden CHECK (orden > 0) -- SUPUESTO: orden positivo
);
CREATE INDEX idx_preg_sel_id_bloque ON pregunta_seleccionada (id_bloque);
CREATE INDEX idx_preg_sel_id_cuestionario ON pregunta_seleccionada (id_cuestionario);
CREATE INDEX idx_preg_sel_id_pregunta ON pregunta_seleccionada (id_pregunta);
COMMENT ON TABLE pregunta_seleccionada IS 'Preguntas seleccionadas dentro de un bloque y cuestionario sin repetición dentro del cuestionario.';

-- 17. Respuesta_Candidato
CREATE TABLE respuesta_candidato (
    id_respuesta                BIGINT GENERATED ALWAYS AS IDENTITY,
    id_pregunta_seleccionada    BIGINT NOT NULL,
    id_item_opcion              BIGINT NOT NULL,
    fecha_respuesta             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_respuesta_candidato PRIMARY KEY (id_respuesta),
    CONSTRAINT uq_respuesta_cand_preg_sel UNIQUE (id_pregunta_seleccionada),
    CONSTRAINT fk_respuesta_cand_preg_sel FOREIGN KEY (id_pregunta_seleccionada)
        REFERENCES pregunta_seleccionada (id_pregunta_seleccionada),
    CONSTRAINT fk_respuesta_cand_item_opcion FOREIGN KEY (id_item_opcion)
        REFERENCES item_opcion (id_item_opcion)
);
CREATE INDEX idx_respuesta_cand_id_pregunta_seleccionada ON respuesta_candidato (id_pregunta_seleccionada);
CREATE INDEX idx_respuesta_cand_id_item_opcion ON respuesta_candidato (id_item_opcion);
COMMENT ON TABLE respuesta_candidato IS 'Respuesta elegida por el candidato para una pregunta seleccionada (como máximo una por pregunta seleccionada).';

-- 18. Resultado
CREATE TABLE resultado (
    id_resultado    BIGINT GENERATED ALWAYS AS IDENTITY,
    id_cuestionario BIGINT NOT NULL,
    fecha_calculo   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    puntaje_total   DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_resultado PRIMARY KEY (id_resultado),
    CONSTRAINT uq_resultado_cuestionario UNIQUE (id_cuestionario),
    CONSTRAINT fk_resultado_cuestionario FOREIGN KEY (id_cuestionario)
        REFERENCES cuestionario (id_cuestionario),
    CONSTRAINT chk_resultado_puntaje_total CHECK (puntaje_total >= 0) -- SUPUESTO: puntaje no negativo
);
CREATE INDEX idx_resultado_id_cuestionario ON resultado (id_cuestionario);
COMMENT ON TABLE resultado IS 'Resultado consolidado de un cuestionario.';

-- 19. Resultado_Competencia
CREATE TABLE resultado_competencia (
    id_resultado_competencia    BIGINT GENERATED ALWAYS AS IDENTITY,
    id_resultado                BIGINT NOT NULL,
    codigo_competencia          VARCHAR(50) NOT NULL,
    puntaje_obtenido            DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_resultado_competencia PRIMARY KEY (id_resultado_competencia),
    CONSTRAINT uq_res_comp_resultado_competencia UNIQUE (id_resultado, codigo_competencia), -- SUPUESTO: un registro por competencia dentro de un resultado
    CONSTRAINT fk_res_comp_resultado FOREIGN KEY (id_resultado)
        REFERENCES resultado (id_resultado),
    CONSTRAINT fk_res_comp_competencia FOREIGN KEY (codigo_competencia)
        REFERENCES competencia (codigo),
    CONSTRAINT chk_res_comp_puntaje CHECK (puntaje_obtenido >= 0) -- SUPUESTO: puntaje no negativo
);
CREATE INDEX idx_res_comp_id_resultado ON resultado_competencia (id_resultado);
CREATE INDEX idx_res_comp_codigo_competencia ON resultado_competencia (codigo_competencia);
COMMENT ON TABLE resultado_competencia IS 'Puntaje obtenido por el candidato en cada competencia.';

-- 20. Resultado_Factor
CREATE TABLE resultado_factor (
    id_resultado_factor         BIGINT GENERATED ALWAYS AS IDENTITY,
    id_resultado_competencia    BIGINT NOT NULL,
    codigo_factor               VARCHAR(50) NOT NULL,
    puntaje_obtenido            DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_resultado_factor PRIMARY KEY (id_resultado_factor),
    CONSTRAINT uq_res_fact_res_comp_factor UNIQUE (id_resultado_competencia, codigo_factor), -- SUPUESTO: un registro por factor dentro del resultado de competencia
    CONSTRAINT fk_res_fact_res_comp FOREIGN KEY (id_resultado_competencia)
        REFERENCES resultado_competencia (id_resultado_competencia),
    CONSTRAINT fk_res_fact_factor FOREIGN KEY (codigo_factor)
        REFERENCES factor (codigo),
    CONSTRAINT chk_res_fact_puntaje CHECK (puntaje_obtenido >= 0) -- SUPUESTO: puntaje no negativo
);
CREATE INDEX idx_res_fact_id_resultado_competencia ON resultado_factor (id_resultado_competencia);
CREATE INDEX idx_res_fact_codigo_factor ON resultado_factor (codigo_factor);
COMMENT ON TABLE resultado_factor IS 'Puntaje obtenido por el candidato en cada factor dentro de una competencia.';

-- Unicidad solo entre registros activos (las bajas son lógicas y no deben bloquear datos nuevos)
ALTER TABLE puesto           DROP CONSTRAINT uq_puesto_nombre;
ALTER TABLE competencia      DROP CONSTRAINT uq_competencia_nombre;
ALTER TABLE factor           DROP CONSTRAINT uq_factor_nombre;
ALTER TABLE factor           DROP CONSTRAINT uq_factor_competencia_orden;
ALTER TABLE opcion_respuesta DROP CONSTRAINT uq_opcion_respuesta_nombre;
ALTER TABLE pregunta         DROP CONSTRAINT uq_pregunta_nombre_por_factor;
ALTER TABLE pregunta         DROP CONSTRAINT uq_pregunta_enunciado_por_factor;

CREATE UNIQUE INDEX uq_puesto_nombre                 ON puesto (nombre) WHERE activo;
CREATE UNIQUE INDEX uq_competencia_nombre            ON competencia (nombre) WHERE activo;
CREATE UNIQUE INDEX uq_factor_nombre                 ON factor (nombre) WHERE activo;
CREATE UNIQUE INDEX uq_factor_competencia_orden      ON factor (codigo_competencia, numero_orden) WHERE activo;
CREATE UNIQUE INDEX uq_opcion_respuesta_nombre       ON opcion_respuesta (nombre) WHERE activo;
CREATE UNIQUE INDEX uq_pregunta_nombre_por_factor    ON pregunta (codigo_factor, nombre) WHERE activo;
CREATE UNIQUE INDEX uq_pregunta_enunciado_por_factor ON pregunta (codigo_factor, enunciado) WHERE activo;

-- Los ítems se reordenan/reemplazan dentro de una misma transacción: la unicidad se verifica al commit
ALTER TABLE item_opcion DROP CONSTRAINT uq_item_opcion_desc_por_opcion;
ALTER TABLE item_opcion DROP CONSTRAINT uq_item_opcion_orden_por_opcion;
ALTER TABLE item_opcion ADD CONSTRAINT uq_item_opcion_desc_por_opcion
    UNIQUE (id_opcion_respuesta, descripcion) DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE item_opcion ADD CONSTRAINT uq_item_opcion_orden_por_opcion
    UNIQUE (id_opcion_respuesta, orden) DEFERRABLE INITIALLY DEFERRED;