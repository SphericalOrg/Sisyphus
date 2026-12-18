package cl.sisyphus.app.core.model

/** Ordenado de menos a más restrictivo: el orden se usa para decidir qué cambio es "menos restrictivo". */
enum class NivelRestriccion { PERMITIDA, FRICCION, LIMITE_TIEMPO, BLOQUEO_TOTAL }

enum class TipoFriccion { ESPERA, FRASE }

enum class OrigenCalendario { GOOGLE, TELEFONO, SISYPHUS }

enum class EstadoOcurrencia { PROGRAMADA, EN_CURSO, TERMINADA, CANCELADA }

enum class ResultadoBloque { PENDIENTE, CUMPLIDO, INCUMPLIDO, SIN_DATOS }

enum class EntidadCambio { PERFIL, PERFIL_APP, LIMITE_DIARIO, CONFIGURACION }

enum class OperacionCambio { CREAR, MODIFICAR, ELIMINAR }

enum class EstadoCambio { PENDIENTE, APLICADO, CANCELADO }

enum class MotivoSinDatos { SERVICIO_DETENIDO, PERMISO_REVOCADO, DISPOSITIVO_APAGADO }
