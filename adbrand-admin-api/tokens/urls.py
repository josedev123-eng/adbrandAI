from django.urls import path

from .views import AlertaLeidaView, ConsumoActualView, HistorialView

urlpatterns = [
    path("consumo-actual/", ConsumoActualView.as_view()),
    path("historial/", HistorialView.as_view()),
    path("alertas/<int:alerta_id>/leida/", AlertaLeidaView.as_view()),
]
