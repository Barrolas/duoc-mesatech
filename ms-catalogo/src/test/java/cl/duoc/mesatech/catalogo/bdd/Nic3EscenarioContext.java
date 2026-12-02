package cl.duoc.mesatech.catalogo.bdd;

public class Nic3EscenarioContext {

    private String contratoJson;
    private boolean persistenciaInvocada;
    private boolean ackInvocado;
    private boolean ackDespuesDePersistencia;
    private String ultimaKafkaKey;
    private String ultimoTopico;
    private Integer primeraParticion;
    private Long primerOffset;
    private Integer segundaParticion;
    private Long segundoOffset;

    public void reset() {
        contratoJson = null;
        persistenciaInvocada = false;
        ackInvocado = false;
        ackDespuesDePersistencia = false;
        ultimaKafkaKey = null;
        ultimoTopico = null;
        primeraParticion = null;
        primerOffset = null;
        segundaParticion = null;
        segundoOffset = null;
    }

    public String getContratoJson() {
        return contratoJson;
    }

    public void setContratoJson(String contratoJson) {
        this.contratoJson = contratoJson;
    }

    public boolean isPersistenciaInvocada() {
        return persistenciaInvocada;
    }

    public void setPersistenciaInvocada(boolean persistenciaInvocada) {
        this.persistenciaInvocada = persistenciaInvocada;
    }

    public boolean isAckInvocado() {
        return ackInvocado;
    }

    public void setAckInvocado(boolean ackInvocado) {
        this.ackInvocado = ackInvocado;
    }

    public boolean isAckDespuesDePersistencia() {
        return ackDespuesDePersistencia;
    }

    public void setAckDespuesDePersistencia(boolean ackDespuesDePersistencia) {
        this.ackDespuesDePersistencia = ackDespuesDePersistencia;
    }

    public String getUltimaKafkaKey() {
        return ultimaKafkaKey;
    }

    public void setUltimaKafkaKey(String ultimaKafkaKey) {
        this.ultimaKafkaKey = ultimaKafkaKey;
    }

    public String getUltimoTopico() {
        return ultimoTopico;
    }

    public void setUltimoTopico(String ultimoTopico) {
        this.ultimoTopico = ultimoTopico;
    }

    public Integer getPrimeraParticion() {
        return primeraParticion;
    }

    public void setPrimeraParticion(Integer primeraParticion) {
        this.primeraParticion = primeraParticion;
    }

    public Long getPrimerOffset() {
        return primerOffset;
    }

    public void setPrimerOffset(Long primerOffset) {
        this.primerOffset = primerOffset;
    }

    public Integer getSegundaParticion() {
        return segundaParticion;
    }

    public void setSegundaParticion(Integer segundaParticion) {
        this.segundaParticion = segundaParticion;
    }

    public Long getSegundoOffset() {
        return segundoOffset;
    }

    public void setSegundoOffset(Long segundoOffset) {
        this.segundoOffset = segundoOffset;
    }
}