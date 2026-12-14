package com.petsalud.usuarios.datos;

import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.MascotaRepository;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Datos de demostración (petsalud.demo.datos=true): un usuario por rol, dos clientes y tres mascotas.
 * Los ids coinciden con los datos de demo de los otros microservicios. Desactivado en las pruebas y en producción.
 */
@Component
@ConditionalOnProperty(name = "petsalud.demo.datos", havingValue = "true")
public class DatosDemo implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);

    private final UsuarioRepository usuarios;
    private final MascotaRepository mascotas;
    private final PasswordEncoder encoder;

    public DatosDemo(UsuarioRepository usuarios, MascotaRepository mascotas, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.mascotas = mascotas;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() > 0) {
            return;
        }
        usuario("admin@petsalud.cl", "Admin2026!", "Marcela", "Fuentes", Rol.ADMIN, true);          // id 1 (gerente)
        usuario("vet@petsalud.cl", "Vet2026!", "Camila", "Rojas", Rol.VETERINARIO, true);           // id 2
        usuario("recepcion@petsalud.cl", "Recepcion2026!", "Javiera", "Soto", Rol.RECEPCIONISTA, true); // id 3
        usuario("inventario@petsalud.cl", "Inventario2026!", "Diego", "Muñoz", Rol.ENCARGADO_INVENTARIO, true); // id 4
        Usuario ana = usuario("ana@mail.cl", "Cliente2026!", "Ana", "Pérez", Rol.CLIENTE, true);    // id 5
        Usuario pedro = usuario("pedro@mail.cl", "Cliente2026!", "Pedro", "González", Rol.CLIENTE, false); // id 6
        mascota("Firulais", "Perro", "Quiltro", LocalDate.of(2022, 5, 10), "M", ana);             // id 1
        mascota("Michi", "Gato", "Siamés", LocalDate.of(2021, 3, 2), "H", ana);                   // id 2
        mascota("Toby", "Perro", "Beagle", LocalDate.of(2019, 11, 20), "M", pedro);              // id 3
        log.info("Datos de demostración cargados: 6 usuarios y 3 mascotas");
    }

    private Usuario usuario(String email, String clave, String nombre, String apellido, Rol rol, boolean promociones) {
        return usuarios.save(Usuario.builder().email(email).password(encoder.encode(clave)).nombre(nombre).apellido(apellido)
                .telefono("+5691234567" + (usuarios.count() + 1)).rol(rol).recibirPromociones(promociones)
                .fechaConsentimiento(LocalDateTime.now()).build());
    }

    private void mascota(String nombre, String especie, String raza, LocalDate nacimiento, String sexo, Usuario propietario) {
        mascotas.save(Mascota.builder().nombre(nombre).especie(especie).raza(raza).fechaNacimiento(nacimiento)
                .sexo(sexo).propietario(propietario).build());
    }
}
