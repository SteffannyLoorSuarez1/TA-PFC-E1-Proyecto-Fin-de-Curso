CREATE TABLE usuarios (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cedula VARCHAR(10) NOT NULL UNIQUE CHECK (length(trim(cedula)) > 0),
    nombres VARCHAR(100) NOT NULL CHECK (length(trim(nombres)) > 0),
    apellidos VARCHAR(100) NOT NULL CHECK (length(trim(apellidos)) > 0),
    correo VARCHAR(150) NOT NULL UNIQUE CHECK (length(trim(correo)) > 0),
    clave_hash VARCHAR(255) NOT NULL CHECK (length(trim(clave_hash)) > 0),
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('ASISTENTE', 'DOCENTE', 'COORDINADOR', 'DECANO')),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
