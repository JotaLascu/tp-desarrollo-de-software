-- =====================================================================
-- Datos de prueba - Capital Humano (Desarrollo de Software 2026)
-- Ejecutar DESPUES de esquema_capital.sql:
--   psql -U postgres -d capital_humano -f db/datos_prueba.sql
-- Credenciales de consultores (LDAP simulado): jperez / 1234   y   admin / admin
-- Candidato de demo con cuestionario ACTIVO: DNI 30111222  clave DEMO0001
-- =====================================================================

BEGIN;

-- Consultores ----------------------------------------------------------
INSERT INTO consultor (id_usuario, legajo, nombre, apellido, email, telefono, activo) VALUES
 ('jperez', 'L-001', 'Juan',  'Pérez',         'jperez@capitalhumano.com', '342-4000001', TRUE),
 ('admin',  'L-000', 'Admin', 'Administrador', 'admin@capitalhumano.com',  NULL,          TRUE);

-- Empresas ---------------------------------------------------------------
INSERT INTO empresa (nombre, descripcion, activo) VALUES
 ('Tecnosoft SRL',        'Desarrollo de software a medida', TRUE),
 ('Banco del Litoral',    'Entidad financiera regional',     TRUE),
 ('Consultora Andina',    'Servicios profesionales',         TRUE);

-- Competencias (jerarquía SINGLE_TABLE: TECNICA / ACTITUDINAL) --------------
INSERT INTO competencia (codigo, nombre, descripcion, activo, tipo_competencia, tecnologia, comportamiento) VALUES
 ('TEC_JAVA',  'Programación en Java',        'Dominio del lenguaje y su ecosistema',    TRUE, 'TECNICA',     'Java / Spring Boot', NULL),
 ('TEC_BD',    'Bases de datos relacionales', 'Modelado y consulta de datos',            TRUE, 'TECNICA',     'SQL / PostgreSQL',   NULL),
 ('TEC_WEB',   'Desarrollo web',              'Frontend moderno y consumo de APIs',      TRUE, 'TECNICA',     'Next.js / React',    NULL),
 ('ACT_EQUIPO','Trabajo en equipo',           'Colaboración con pares',                  TRUE, 'ACTITUDINAL', NULL, 'Colabora, escucha y comparte conocimiento'),
 ('ACT_COM',   'Comunicación efectiva',       'Claridad al transmitir ideas',            TRUE, 'ACTITUDINAL', NULL, 'Comunica con claridad en forma oral y escrita'),
 ('TEC_SINFAC','Competencia sin factores',    'Sirve para probar un puesto no evaluable',TRUE, 'TECNICA',     'Sin definir',        NULL);

-- Factores -----------------------------------------------------------------
INSERT INTO factor (codigo, codigo_competencia, nombre, descripcion, numero_orden, activo) VALUES
 ('JAVA_POO',   'TEC_JAVA',   'Programación orientada a objetos', 'Encapsulamiento, herencia y polimorfismo', 1, TRUE),
 ('JAVA_COLEC', 'TEC_JAVA',   'Colecciones y streams',            'Uso de colecciones y lambdas',              2, TRUE),
 ('BD_CONSULT', 'TEC_BD',     'Consultas SQL',                    'SELECT, JOIN y agregaciones',               1, TRUE),
 ('BD_MODELADO','TEC_BD',     'Modelado relacional',              'Normalización y claves',                    2, TRUE),
 ('WEB_REACT',  'TEC_WEB',    'Componentes React',                'Estado, props y hooks',                     1, TRUE),
 ('WEB_API',    'TEC_WEB',    'Consumo de APIs REST',             'Fetch, errores y feedback al usuario',      2, TRUE),
 ('EQ_COLAB',   'ACT_EQUIPO', 'Colaboración',                     'Aporta al logro común',                     1, TRUE),
 ('EQ_CONFL',   'ACT_EQUIPO', 'Resolución de conflictos',         'Gestiona desacuerdos con respeto',          2, TRUE),
 ('COM_ORAL',   'ACT_COM',    'Comunicación oral',                'Expone con claridad',                       1, TRUE),
 ('COM_ESCR',   'ACT_COM',    'Comunicación escrita',             'Redacta documentos comprensibles',          2, TRUE);

-- Opciones de respuesta (escalas) --------------------------------------------
INSERT INTO opcion_respuesta (nombre, descripcion, activo) VALUES
 ('Escala de acuerdo (1-5)', 'Nivel de acuerdo con la afirmación', TRUE),
 ('Frecuencia (3 niveles)',  'Con qué frecuencia ocurre',          TRUE);

INSERT INTO item_opcion (id_opcion_respuesta, descripcion, orden) VALUES
 (1, 'Totalmente en desacuerdo', 1),
 (1, 'En desacuerdo',            2),
 (1, 'Ni de acuerdo ni en desacuerdo', 3),
 (1, 'De acuerdo',               4),
 (1, 'Totalmente de acuerdo',    5),
 (2, 'Nunca',     1),
 (2, 'A veces',   2),
 (2, 'Siempre',   3);

-- Preguntas -------------------------------------------------------------------
-- Cada factor tiene 3 preguntas activas (se eligen 2 al azar por factor al evaluar).

INSERT INTO pregunta (codigo_factor, id_opcion_respuesta, nombre, enunciado, descripcion, activo) VALUES
 ('JAVA_POO', 1, 'JAVA_POO_P1', 'ME RESULTA NATURAL DISEÑAR CLASES CON RESPONSABILIDADES BIEN DEFINIDAS.', NULL, TRUE),
 ('JAVA_POO', 1, 'JAVA_POO_P2', 'USO HERENCIA Y POLIMORFISMO PARA EVITAR CÓDIGO DUPLICADO.', NULL, TRUE),
 ('JAVA_POO', 1, 'JAVA_POO_P3', 'ENCAPSULO EL ESTADO INTERNO DE MIS OBJETOS Y EXPONGO SOLO LO NECESARIO.', NULL, TRUE),
 ('JAVA_COLEC', 1, 'JAVA_COLEC_P1', 'PUEDO RESOLVER TRANSFORMACIONES DE DATOS USANDO STREAMS Y LAMBDAS.', NULL, TRUE),
 ('JAVA_COLEC', 1, 'JAVA_COLEC_P2', 'ELIJO LA COLECCIÓN ADECUADA SEGÚN EL PROBLEMA (LIST, SET, MAP).', NULL, TRUE),
 ('JAVA_COLEC', 1, 'JAVA_COLEC_P3', 'MANEJO OPTIONAL PARA EVITAR REFERENCIAS NULAS.', NULL, TRUE),
 ('BD_CONSULT', 1, 'BD_CONSULT_P1', 'ESCRIBO CONSULTAS CON JOIN SOBRE VARIAS TABLAS SIN AYUDA.', NULL, TRUE),
 ('BD_CONSULT', 1, 'BD_CONSULT_P2', 'USO AGRUPAMIENTOS Y FUNCIONES DE AGREGACIÓN CORRECTAMENTE.', NULL, TRUE),
 ('BD_CONSULT', 1, 'BD_CONSULT_P3', 'REVISO EL PLAN DE EJECUCIÓN CUANDO UNA CONSULTA ES LENTA.', NULL, TRUE),
 ('BD_MODELADO', 1, 'BD_MODELADO_P1', 'NORMALIZO UN MODELO DE DATOS HASTA TERCERA FORMA NORMAL.', NULL, TRUE),
 ('BD_MODELADO', 1, 'BD_MODELADO_P2', 'DEFINO CLAVES PRIMARIAS Y FORÁNEAS PARA GARANTIZAR LA INTEGRIDAD.', NULL, TRUE),
 ('BD_MODELADO', 1, 'BD_MODELADO_P3', 'MODELO RELACIONES MUCHOS A MUCHOS CON TABLAS INTERMEDIAS.', NULL, TRUE),
 ('WEB_REACT', 1, 'WEB_REACT_P1', 'SEPARO LA INTERFAZ EN COMPONENTES REUTILIZABLES.', NULL, TRUE),
 ('WEB_REACT', 1, 'WEB_REACT_P2', 'ADMINISTRO EL ESTADO DE UN COMPONENTE CON HOOKS DE FORMA ORDENADA.', NULL, TRUE),
 ('WEB_REACT', 1, 'WEB_REACT_P3', 'EVITO RENDERIZADOS INNECESARIOS EN MIS COMPONENTES.', NULL, TRUE),
 ('WEB_API', 1, 'WEB_API_P1', 'MANEJO LOS ERRORES DE UNA API Y LOS COMUNICO CLARAMENTE AL USUARIO.', NULL, TRUE),
 ('WEB_API', 1, 'WEB_API_P2', 'MUESTRO ESTADOS DE CARGA MIENTRAS ESPERO UNA RESPUESTA DEL SERVIDOR.', NULL, TRUE),
 ('WEB_API', 1, 'WEB_API_P3', 'VALIDO LOS DATOS EN EL CLIENTE ANTES DE ENVIARLOS.', NULL, TRUE),
 ('EQ_COLAB', 1, 'EQ_COLAB_P1', 'OFREZCO AYUDA A MIS COMPAÑEROS CUANDO LA NECESITAN.', NULL, TRUE),
 ('EQ_COLAB', 1, 'EQ_COLAB_P2', 'COMPARTO LO QUE APRENDO CON EL RESTO DEL EQUIPO.', NULL, TRUE),
 ('EQ_COLAB', 1, 'EQ_COLAB_P3', 'ASUMO MI PARTE DEL TRABAJO SIN QUE ME LO TENGAN QUE RECORDAR.', NULL, TRUE),
 ('EQ_CONFL', 1, 'EQ_CONFL_P1', 'ESCUCHO LA POSTURA DEL OTRO ANTES DE DEFENDER LA MÍA.', NULL, TRUE),
 ('EQ_CONFL', 1, 'EQ_CONFL_P2', 'BUSCO ACUERDOS CUANDO HAY UN DESACUERDO EN EL EQUIPO.', NULL, TRUE),
 ('EQ_CONFL', 2, 'EQ_CONFL_P3', 'MANTENGO LA CALMA EN DISCUSIONES TÉCNICAS.', NULL, TRUE),
 ('COM_ORAL', 1, 'COM_ORAL_P1', 'EXPLICO IDEAS COMPLEJAS CON LENGUAJE SENCILLO.', NULL, TRUE),
 ('COM_ORAL', 1, 'COM_ORAL_P2', 'ADAPTO MI MENSAJE A LA AUDIENCIA QUE TENGO ENFRENTE.', NULL, TRUE),
 ('COM_ORAL', 2, 'COM_ORAL_P3', 'PREPARO MIS PRESENTACIONES ORALES CON ANTICIPACIÓN.', NULL, TRUE),
 ('COM_ESCR', 1, 'COM_ESCR_P1', 'REDACTO CORREOS Y DOCUMENTOS CLAROS Y SIN AMBIGÜEDADES.', NULL, TRUE),
 ('COM_ESCR', 1, 'COM_ESCR_P2', 'REVISO MIS TEXTOS ANTES DE ENVIARLOS.', NULL, TRUE),
 ('COM_ESCR', 1, 'COM_ESCR_P3', 'ESTRUCTURO LA DOCUMENTACIÓN PARA QUE OTROS LA ENTIENDAN RÁPIDO.', NULL, TRUE);

-- Ponderaciones: cada pregunta suma 10 entre sus ítems.
--   Escala 1-5 : 0, 0, 1, 3, 6   -> el mejor ítem aporta 6 puntos
--   Frecuencia : 0, 3, 7          -> el mejor ítem aporta 7 puntos
INSERT INTO ponderacion_pregunta (id_pregunta, id_item_opcion, ponderacion)
SELECT p.id_pregunta, i.id_item_opcion,
       CASE WHEN p.id_opcion_respuesta = 1 THEN (ARRAY[0,0,1,3,6])[i.orden]
            ELSE (ARRAY[0,3,7])[i.orden] END
FROM pregunta p
JOIN item_opcion i ON i.id_opcion_respuesta = p.id_opcion_respuesta;

-- Puestos y competencias requeridas ----------------------------------------
INSERT INTO puesto (codigo, id_empresa, nombre, descripcion, activo) VALUES
 ('DEV_BACK', (SELECT id_empresa FROM empresa WHERE nombre = 'Tecnosoft SRL'),     'Desarrollador Backend', 'Desarrollo de APIs REST con Java',             TRUE),
 ('DEV_FULL', (SELECT id_empresa FROM empresa WHERE nombre = 'Tecnosoft SRL'),     'Desarrollador Full Stack', 'Backend Java + frontend Next.js',           TRUE),
 ('ANALISTA', (SELECT id_empresa FROM empresa WHERE nombre = 'Banco del Litoral'), 'Analista Funcional',    'Relevamiento y documentación de requisitos', TRUE),
 ('SIN_EVAL', (SELECT id_empresa FROM empresa WHERE nombre = 'Consultora Andina'), 'Puesto no evaluable',   'Su competencia no tiene factores ni preguntas', TRUE);

INSERT INTO puesto_competencia (codigo_puesto, codigo_competencia, puntaje_minimo) VALUES
 ('DEV_BACK', 'TEC_JAVA',   3.0),
 ('DEV_BACK', 'TEC_BD',     2.5),
 ('DEV_BACK', 'ACT_EQUIPO', 2.0),
 ('DEV_FULL', 'TEC_JAVA',   3.0),
 ('DEV_FULL', 'TEC_WEB',    3.0),
 ('ANALISTA', 'ACT_EQUIPO', 2.5),
 ('ANALISTA', 'ACT_COM',    3.0),
 ('SIN_EVAL', 'TEC_SINFAC', 5.0);

-- Candidatos ------------------------------------------------------------------
INSERT INTO candidato (nro_candidato, nombre, apellido, tipo_documento, nro_documento, fecha_nacimiento, genero, nacionalidad, email, escolaridad, eliminado) VALUES
 (1001, 'Ana',      'Gómez',     'DNI', '30111222', '1992-03-14', 'M', 'Argentina', 'ana.gomez@example.com',      'Universitaria completa', FALSE),
 (1002, 'Luis',     'Pereyra',   'DNI', '28999111', '1989-11-02', 'H', 'Argentina', 'luis.pereyra@example.com',   'Universitaria completa', FALSE),
 (1003, 'Marta',    'Sosa',      'DNI', '33444555', '1995-07-21', 'M', 'Argentina', 'marta.sosa@example.com',     'Terciaria completa',     FALSE),
 (1004, 'Diego',    'Ramírez',   'DNI', '31222333', '1991-01-30', 'H', 'Argentina', 'diego.ramirez@example.com',  'Universitaria incompleta', FALSE),
 (1005, 'Lucía',    'Fernández', 'DNI', '35666777', '1997-09-09', 'M', 'Argentina', 'lucia.fernandez@example.com','Universitaria completa', FALSE),
 (1006, 'Tomás',    'Acosta',    'DNI', '29888000', '1988-05-17', 'H', 'Argentina', 'tomas.acosta@example.com',   'Secundaria completa',    FALSE),
 (1007, 'Valentina','Ibarra',    'LC',  '4123456',  '1993-12-25', 'M', 'Argentina', 'valentina.ibarra@example.com','Universitaria completa', FALSE),
 (1008, 'Martín',   'Quiroga',   'DNI', '36111999', '1998-04-04', 'H', 'Argentina', 'martin.quiroga@example.com', 'Terciaria incompleta',   FALSE),
 (1009, 'Sofía',    'Navarro',   'PP',  'AA123456', '1990-08-08', 'M', 'Uruguaya',  'sofia.navarro@example.com',  'Universitaria completa', FALSE),
 (1010, 'Pablo',    'Méndez',    'DNI', '27555444', '1986-02-19', 'H', 'Argentina', 'pablo.mendez@example.com',   'Posgrado',               FALSE),
 (1011, 'Carla',    'Benítez',   'DNI', '34777888', '1996-06-06', 'M', 'Argentina', 'carla.benitez@example.com',  'Universitaria completa', FALSE),
 (1012, 'Nicolás',  'Ortiz',     'DNI', '32000111', '1994-10-10', 'H', 'Argentina', 'nicolas.ortiz@example.com',  'Universitaria completa', FALSE);

-- Evaluación de demo para DEV_BACK -------------------------------------------
-- 4 cuestionarios COMPLETOS con resultado (para emitir el orden de mérito, CU28)
-- y 1 cuestionario ACTIVO para completar (CU26): DNI 30111222 / clave DEMO0001.
INSERT INTO evaluacion (codigo_puesto, id_usuario_consultor) VALUES ('DEV_BACK', 'jperez');

INSERT INTO cuestionario (id_evaluacion, nro_candidato, clave_acceso, fecha_inicio, fecha_fin, tiempo_maximo, cantidad_accesos, ultimo_ingreso, estado) VALUES
 (1, 1002, 'DEMOC002', now() - interval '2 days',  now() - interval '2 days' + interval '35 minutes', 60, 1, now() - interval '2 days',  'COMPLETO'),
 (1, 1003, 'DEMOC003', now() - interval '2 days',  now() - interval '2 days' + interval '40 minutes', 60, 1, now() - interval '2 days',  'COMPLETO'),
 (1, 1004, 'DEMOC004', now() - interval '1 day',   now() - interval '1 day'  + interval '28 minutes', 60, 2, now() - interval '1 day',   'COMPLETO'),
 (1, 1005, 'DEMOC005', now() - interval '1 day',   now() - interval '1 day'  + interval '50 minutes', 60, 1, now() - interval '1 day',   'COMPLETO'),
 (1, 1001, 'DEMO0001', NULL, NULL, 60, 0, NULL, 'ACTIVO');

-- Resultados: (nro_candidato, puntaje por competencia TEC_JAVA, TEC_BD, ACT_EQUIPO)
DO $$
DECLARE
  r RECORD;
  v_cu BIGINT; v_res BIGINT; v_rc BIGINT;
  c RECORD;
  total DOUBLE PRECISION;
BEGIN
  FOR r IN SELECT * FROM (VALUES
      (1002, 5.5, 4.5, 4.0),
      (1003, 4.0, 3.5, 5.0),
      (1004, 2.5, 3.0, 4.5),
      (1005, 3.0, 2.0, 1.5)
  ) AS t(nro, java, bd, eq) LOOP
    SELECT id_cuestionario INTO v_cu FROM cuestionario WHERE nro_candidato = r.nro AND id_evaluacion = 1;
    total := (r.java + r.bd + r.eq) / 3.0;
    INSERT INTO resultado (id_cuestionario, puntaje_total) VALUES (v_cu, total) RETURNING id_resultado INTO v_res;
    FOR c IN SELECT * FROM (VALUES ('TEC_JAVA', r.java), ('TEC_BD', r.bd), ('ACT_EQUIPO', r.eq)) AS x(cod, pun) LOOP
      INSERT INTO resultado_competencia (id_resultado, codigo_competencia, puntaje_obtenido)
      VALUES (v_res, c.cod, c.pun) RETURNING id_resultado_competencia INTO v_rc;
      INSERT INTO resultado_factor (id_resultado_competencia, codigo_factor, puntaje_obtenido)
      SELECT v_rc, f.codigo, c.pun FROM factor f WHERE f.codigo_competencia = c.cod;
    END LOOP;
  END LOOP;
END $$;

-- Bloques y preguntas del cuestionario ACTIVO de demo (2 preguntas por factor, 3 por bloque)
DO $$
DECLARE
  v_cu BIGINT; v_bloque BIGINT; r RECORD; n INT := 0; b INT := 0; ord INT := 0;
BEGIN
  SELECT id_cuestionario INTO v_cu FROM cuestionario WHERE clave_acceso = 'DEMO0001';
  FOR r IN
    SELECT x.id_pregunta
    FROM (SELECT p.id_pregunta, p.codigo_factor,
                 row_number() OVER (PARTITION BY p.codigo_factor ORDER BY p.id_pregunta) AS rn
          FROM pregunta p
          JOIN factor f ON f.codigo = p.codigo_factor
          JOIN puesto_competencia pc ON pc.codigo_competencia = f.codigo_competencia
          WHERE pc.codigo_puesto = 'DEV_BACK') x
    WHERE x.rn <= 2
    ORDER BY x.id_pregunta
  LOOP
    IF n % 3 = 0 THEN
      b := b + 1; ord := 0;
      INSERT INTO bloque_cuestionario (id_cuestionario, numero, completado)
      VALUES (v_cu, b, FALSE) RETURNING id_bloque INTO v_bloque;
    END IF;
    n := n + 1; ord := ord + 1;
    INSERT INTO pregunta_seleccionada (id_bloque, id_cuestionario, id_pregunta, orden)
    VALUES (v_bloque, v_cu, r.id_pregunta, ord);
  END LOOP;
END $$;

COMMIT;
