package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Token de un solo uso con vigencia de 15 minutos (RNF04), tabla {@code token_un_solo_uso}.
 * La columna {@code tipo} del DER actúa como discriminador entre sus dos subclases.
 */
@Entity
@Table(name = "token_un_solo_uso")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo", length = 20, discriminatorType = DiscriminatorType.STRING)
public abstract class TokenUnSoloUso {

    /** Vigencia de todo token desde su emisión (RNF04). */
    public static final Duration VIGENCIA = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "legajo_alumno", nullable = false)
    private Alumno alumno;

    @Column(name = "valor", length = 64, nullable = false, unique = true)
    private String valor;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDateTime fechaVencimiento;

    @Column(name = "usado", nullable = false)
    private boolean usado;

    /** Constructor requerido por JPA. */
    protected TokenUnSoloUso() {
    }

    /**
     * Emite un token que vence 15 minutos después de su emisión.
     *
     * @param alumno       alumno destinatario
     * @param valor        valor del token
     * @param fechaEmision fecha y hora de emisión
     */
    protected TokenUnSoloUso(Alumno alumno, String valor, LocalDateTime fechaEmision) {
        this.alumno = alumno;
        this.valor = valor;
        // Se trunca a microsegundos (precisión de TIMESTAMP en PostgreSQL) para cumplir
        // exactamente la restricción fecha_vencimiento = fecha_emision + 15 minutos.
        this.fechaEmision = fechaEmision.withNano((fechaEmision.getNano() / 1_000) * 1_000);
        this.fechaVencimiento = this.fechaEmision.plus(VIGENCIA);
        this.usado = false;
    }

    /**
     * Indica si el token puede usarse: no fue usado y no venció.
     *
     * @param ahora instante de referencia
     * @return {@code true} si está vigente
     */
    public boolean estaVigente(LocalDateTime ahora) {
        return !usado && ahora.isBefore(fechaVencimiento);
    }

    /** Marca el token como usado: no puede volver a utilizarse. */
    public void marcarUsado() {
        this.usado = true;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return alumno destinatario */
    public Alumno getAlumno() {
        return alumno;
    }

    /** @return valor del token */
    public String getValor() {
        return valor;
    }

    /** @return fecha y hora de emisión */
    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    /** @return fecha y hora de vencimiento */
    public LocalDateTime getFechaVencimiento() {
        return fechaVencimiento;
    }

    /** @return {@code true} si ya se usó */
    public boolean isUsado() {
        return usado;
    }
}
