from django.db import models


class ConsumoToken(models.Model):
    """Tokens de IA que gastó una empresa en una generación (HU 17). La tabla la crea Flyway (V30) y la llena Spring."""

    usuario_id = models.BigIntegerField()  # la empresa que pidió la generación
    origen = models.CharField(max_length=30)  # ANUNCIO, REGENERAR_ANUNCIO o KIT_MARCA
    modelo = models.CharField(max_length=120, null=True, blank=True)
    tokens_entrada = models.IntegerField(default=0)
    tokens_salida = models.IntegerField(default=0)
    tokens_total = models.IntegerField()
    simulado = models.BooleanField(default=False)
    fecha = models.DateTimeField()

    class Meta:
        managed = False  # la tabla la crea Flyway (V30)
        db_table = "consumo_token"

    def __str__(self):
        return f"Empresa {self.usuario_id}: {self.tokens_total} tokens ({self.origen})"


class LimiteTokens(models.Model):
    """Límite mensual de tokens y porcentaje de aviso (HU 19). La tabla la crea Flyway (V31).

    usuario_id vacío es el límite por defecto para todas las empresas.
    """

    usuario_id = models.BigIntegerField(null=True, blank=True, unique=True)
    limite_mensual = models.BigIntegerField()
    porcentaje_aviso = models.IntegerField(default=80)
    actualizado = models.DateTimeField(auto_now=True)

    class Meta:
        managed = False  # la tabla la crea Flyway (V31)
        db_table = "limite_tokens"

    def __str__(self):
        quien = f"Empresa {self.usuario_id}" if self.usuario_id else "Por defecto"
        return f"{quien}: {self.limite_mensual} tokens, aviso al {self.porcentaje_aviso} %"


class ConsumoMensual(models.Model):
    """Tokens de cada empresa agrupados por mes (HU 20). Es la vista vista_consumo_token_mensual de Flyway (V32).

    Solo se lee. Una fila por mes y empresa, por eso la clave es (mes, usuario_id).
    """

    pk = models.CompositePrimaryKey("mes", "usuario_id")
    mes = models.DateField()  # el primer día del mes
    usuario_id = models.BigIntegerField()
    tokens = models.BigIntegerField()
    generaciones = models.BigIntegerField()

    class Meta:
        managed = False  # es una vista de Flyway (V32)
        db_table = "vista_consumo_token_mensual"

    def __str__(self):
        return f"{self.mes:%Y-%m} empresa {self.usuario_id}: {self.tokens} tokens"


class ConsumoImagen(models.Model):
    """Una imagen generada con IA (control de gasto). La tabla la crea Flyway (V40) y la llena Spring.

    BORRADOR: las 4 opciones del anuncio (IA gratis, Cloudflare). RETOQUE: editar la opción elegida (IA de pago, OpenRouter).
    VIDEO (HU 66): un video con IA del plan Premium (OpenRouter); "costo" guarda lo que cobró en dólares.
    """

    BORRADOR = "BORRADOR"
    RETOQUE = "RETOQUE"
    VIDEO = "VIDEO"

    usuario_id = models.BigIntegerField()  # la empresa que pidió la imagen
    tipo = models.CharField(max_length=20)
    proveedor = models.CharField(max_length=20)  # simulado, cloudflare u openrouter
    simulado = models.BooleanField(default=False)
    costo = models.DecimalField(max_digits=10, decimal_places=4, null=True, blank=True)  # V75, solo videos
    fecha = models.DateTimeField()

    class Meta:
        managed = False  # la tabla la crea Flyway (V40)
        db_table = "consumo_imagen"

    def __str__(self):
        return f"Empresa {self.usuario_id}: {self.tipo} con {self.proveedor}"


class AlertaAdmin(models.Model):
    """HU 19: alerta cuando una empresa llega al aviso de su cupo de tokens (CUPO_AVISO) o lo agota (CUPO_AGOTADO).

    La crea Spring al registrar el consumo (V80), una sola por empresa, mes y tipo. Django solo la lee y la marca leída.
    """

    CUPO_AVISO = "CUPO_AVISO"
    CUPO_AGOTADO = "CUPO_AGOTADO"

    tipo = models.CharField(max_length=30)
    usuario_id = models.BigIntegerField()
    periodo = models.CharField(max_length=7)
    mensaje = models.CharField(max_length=300)
    leida = models.BooleanField(default=False)
    fecha = models.DateTimeField()

    class Meta:
        managed = False  # la tabla la crea Flyway (V80)
        db_table = "alerta_admin"
        ordering = ["-fecha"]

    def __str__(self):
        return f"{self.tipo} empresa {self.usuario_id} ({self.periodo})"
