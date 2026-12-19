package cl.nexogamer.eventos;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RepositorioAvisos extends JpaRepository<Aviso, Long> {
    List<Aviso> findAllByOrderByIdAsc();
    List<Aviso> findBySeccionOrderByIdAsc(String seccion);
    List<Aviso> findBySeccionAndEventoIdOrderByIdAsc(String seccion,Long eventoId);
}
