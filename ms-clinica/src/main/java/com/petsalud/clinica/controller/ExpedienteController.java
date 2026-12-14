package com.petsalud.clinica.controller;

import com.petsalud.clinica.dto.ExpedienteRequest;
import com.petsalud.clinica.dto.ResumenRecordatorios;
import com.petsalud.clinica.entity.AuditoriaAcceso;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.entity.TipoRegistroClinico;
import com.petsalud.clinica.hateoas.ClinicaAssembler;
import com.petsalud.clinica.service.ExpedienteService;
import com.petsalud.clinica.service.RecordatorioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Expedientes médicos", description = "Historial clínico digital: vacunas, desparasitaciones, diagnósticos, tratamientos y laboratorio. Cada acceso queda auditado")
public class ExpedienteController {

    private final ExpedienteService service;
    private final RecordatorioService recordatorios;
    private final ClinicaAssembler assembler;

    public ExpedienteController(ExpedienteService service, RecordatorioService recordatorios, ClinicaAssembler assembler) {
        this.service = service;
        this.recordatorios = recordatorios;
        this.assembler = assembler;
    }

    @Operation(operationId = "listarExpedientes", summary = "Listar todos los registros médicos", description = "VETERINARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Registros")})
    @GetMapping("/api/expedientes")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarExpedientes() {
        return ResponseEntity.ok(CollectionModel.of(service.todos().stream().map(assembler::expediente).toList(),
                linkTo(methodOn(ExpedienteController.class).listarExpedientes()).withSelfRel()));
    }

    @Operation(summary = "Agregar un registro al historial",
            description = "Solo VETERINARIO; el registro queda firmado por el veterinario autenticado. Vacunas y desparasitaciones exigen la "
                    + "próxima dosis (genera el recordatorio automático); laboratorio exige el resultado; consulta, control y cirugía exigen diagnóstico y tratamiento.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro creado"),
            @ApiResponse(responseCode = "400", description = "Faltan los datos clínicos que exige el tipo de registro"),
            @ApiResponse(responseCode = "404", description = "La mascota no existe"),
            @ApiResponse(responseCode = "503", description = "ms-usuarios no disponible")
    })
    @PostMapping("/api/expedientes")
    public ResponseEntity<EntityModel<ExpedienteMedico>> registrar(@RequestBody ExpedienteRequest solicitud) {
        EntityModel<ExpedienteMedico> m = assembler.expediente(service.registrar(solicitud));
        return ResponseEntity.created(m.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(m);
    }

    @Operation(summary = "Obtener un registro médico", description = "Personal clínico o el dueño de la mascota.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/api/expedientes/{id}")
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistro(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.expediente(service.obtener(id)));
    }

    @Operation(summary = "Historial clínico de una mascota",
            description = "Personal clínico o el dueño (derecho de acceso). Filtro opcional por tipo, por ejemplo solo VACUNACION.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Registros, del más reciente al más antiguo")})
    @GetMapping("/api/expedientes/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> historial(
            @Parameter(example = "1") @PathVariable Long mascotaId,
            @Parameter(description = "Tipo de registro", example = "VACUNACION") @RequestParam(required = false) TipoRegistroClinico tipo) {
        return ResponseEntity.ok(CollectionModel.of(service.historial(mascotaId, tipo).stream().map(assembler::expediente).toList(),
                linkTo(methodOn(ExpedienteController.class).historial(mascotaId, tipo)).withSelfRel(),
                linkTo(methodOn(CitaController.class).citasDeMascota(mascotaId)).withRel("citas-mascota")));
    }

    @Operation(summary = "Eliminar un registro médico", description = "Solo ADMIN; queda auditado.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @DeleteMapping("/api/expedientes/{id}")
    public ResponseEntity<Void> eliminarRegistro(@Parameter(example = "1") @PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Auditoría de accesos a datos médicos", description = "Quién leyó, creó o eliminó información médica y cuándo. Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Accesos, del más reciente al más antiguo")})
    @GetMapping("/api/auditoria/expedientes")
    public ResponseEntity<CollectionModel<AuditoriaAcceso>> auditoria(
            @Parameter(description = "Filtrar por mascota", example = "1") @RequestParam(required = false) Long mascotaId) {
        return ResponseEntity.ok(CollectionModel.of(service.auditoria(mascotaId),
                linkTo(methodOn(ExpedienteController.class).auditoria(mascotaId)).withSelfRel()));
    }

    @Operation(summary = "Ejecutar los recordatorios ahora",
            description = "El proceso corre solo todos los días a las 09:00; este endpoint permite lanzarlo manualmente. Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Resumen de recordatorios enviados")})
    @PostMapping("/api/recordatorios/ejecutar")
    public ResponseEntity<ResumenRecordatorios> ejecutarRecordatorios() {
        return ResponseEntity.ok(recordatorios.ejecutar());
    }
}
