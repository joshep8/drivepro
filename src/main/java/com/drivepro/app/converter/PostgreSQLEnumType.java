package com.drivepro.app.converter;

import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.UserType;

import java.io.Serializable;
import java.sql.*;

/**
 * Tipo Hibernate personalizado para ENUMs nativos de PostgreSQL.
 *
 * Problema: @Enumerated(EnumType.STRING) envía el valor como VARCHAR,
 * pero PostgreSQL exige un cast explícito al tipo ENUM nativo.
 * Este tipo resuelve el error:
 *   "column X is of type estado_usuario but expression is of type character varying"
 *
 * Uso en la entidad:
 *   @Type(PostgreSQLEnumType.class)
 *   @Column(name = "estado_usuario", columnDefinition = "estado_usuario")
 *   private EstadoUsuario estadoUsuario;
 */
public class PostgreSQLEnumType implements UserType<Enum> {

    @Override
    public int getSqlType() {
        return Types.OTHER;
    }

    @Override
    public Class<Enum> returnedClass() {
        return Enum.class;
    }

    @Override
    public boolean equals(Enum x, Enum y) {
        return x == y;
    }

    @Override
    public int hashCode(Enum x) {
        return x == null ? 0 : x.hashCode();
    }

    @Override
    public Enum nullSafeGet(ResultSet rs, int position,
                            SharedSessionContractImplementor session,
                            Object owner) throws SQLException {
        // No se usa directamente — las entidades usan @Enumerated
        return null;
    }

    @Override
    public void nullSafeSet(PreparedStatement st, Enum value, int index,
                            SharedSessionContractImplementor session) throws SQLException {
        if (value == null) {
            st.setNull(index, Types.OTHER);
        } else {
            // Envía como objeto nativo de PostgreSQL (no como VARCHAR)
            st.setObject(index, value.name(), Types.OTHER);
        }
    }

    @Override
    public Enum deepCopy(Enum value) {
        return value;
    }

    @Override
    public boolean isMutable() {
        return false;
    }

    @Override
    public Serializable disassemble(Enum value) {
        return value == null ? null : value.name();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Enum assemble(Serializable cached, Object owner) {
        return null;
    }
}
