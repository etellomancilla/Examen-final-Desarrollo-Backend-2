package com.petsalud.backendpetsalud.config;

/** Ejemplos de respuestas HAL usados en la documentación de los endpoints principales. */
public final class EjemplosOpenApi {

    private EjemplosOpenApi() {
    }

    public static final String CITA = """
            {
              "id": 15,
              "fechaHora": "2026-12-20T10:30:00",
              "estado": "AGENDADA",
              "motivo": "Control anual y vacuna antirrábica",
              "mascota": { "id": 1, "nombre": "Firulais", "especie": "Perro", "raza": "Quiltro", "edad": 3 },
              "veterinario": { "id": 3, "email": "vet@petsalud.cl", "nombre": "Camila", "rol": "VETERINARIO" },
              "_links": {
                "self": { "href": "http://localhost:8080/api/citas/15" },
                "mascota": { "href": "http://localhost:8080/api/mascotas/1" },
                "citas-mascota": { "href": "http://localhost:8080/api/citas/mascota/1" },
                "expediente-mascota": { "href": "http://localhost:8080/api/expedientes/mascota/1" },
                "agenda-veterinario": { "href": "http://localhost:8080/api/citas/veterinario/3" },
                "completar": { "href": "http://localhost:8080/api/citas/15/estado?estado=COMPLETADA" },
                "cancelar": { "href": "http://localhost:8080/api/citas/15" },
                "citas": { "href": "http://localhost:8080/api/citas" }
              }
            }""";

    public static final String LISTA_CITAS = """
            {
              "_embedded": {
                "citas": [
                  {
                    "id": 15,
                    "fechaHora": "2026-12-20T10:30:00",
                    "estado": "AGENDADA",
                    "motivo": "Control anual y vacuna antirrábica",
                    "_links": {
                      "self": { "href": "http://localhost:8080/api/citas/15" },
                      "mascota": { "href": "http://localhost:8080/api/mascotas/1" }
                    }
                  }
                ]
              },
              "_links": {
                "self": { "href": "http://localhost:8080/api/citas" }
              }
            }""";

    public static final String EXPEDIENTE = """
            {
              "id": 8,
              "fecha": "2026-12-20T11:05:00",
              "descripcion": "Consulta por vómitos y decaimiento",
              "diagnostico": "Gastroenteritis aguda",
              "tratamiento": "Dieta blanda por 3 días y metoclopramida",
              "mascota": { "id": 1, "nombre": "Firulais", "especie": "Perro" },
              "veterinario": { "id": 3, "email": "vet@petsalud.cl", "rol": "VETERINARIO" },
              "_links": {
                "self": { "href": "http://localhost:8080/api/expedientes/8" },
                "mascota": { "href": "http://localhost:8080/api/mascotas/1" },
                "historial-mascota": { "href": "http://localhost:8080/api/expedientes/mascota/1" },
                "citas-mascota": { "href": "http://localhost:8080/api/citas/mascota/1" },
                "expedientes": { "href": "http://localhost:8080/api/expedientes" }
              }
            }""";

    public static final String VENTA = """
            {
              "id": 50,
              "fecha": "2026-12-20T12:00:00",
              "total": 20980,
              "puntosGanados": 20,
              "usuario": { "id": 2, "email": "ana@mail.cl", "rol": "CLIENTE" },
              "productos": [
                { "id": 1, "nombre": "Alimento Premium Adulto 3 kg", "precio": 15990, "categoria": "Alimentos" },
                { "id": 4, "nombre": "Collar antipulgas", "precio": 4990, "categoria": "Accesorios" }
              ],
              "_links": {
                "self": { "href": "http://localhost:8080/api/ventas/50" },
                "producto": [
                  { "href": "http://localhost:8080/api/productos/1" },
                  { "href": "http://localhost:8080/api/productos/4" }
                ],
                "ventas-cliente": { "href": "http://localhost:8080/api/ventas/usuario/2" },
                "saldo-puntos": { "href": "http://localhost:8080/api/recompensas/usuario/2/saldo" }
              }
            }""";
}
