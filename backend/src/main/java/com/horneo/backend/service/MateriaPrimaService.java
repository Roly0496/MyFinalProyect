package com.horneo.backend.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.horneo.backend.entity.MateriaPrima;
import com.horneo.backend.entity.Unidad;
import com.horneo.backend.exception.RecursoNoEncontradoException;
import com.horneo.backend.exception.ReglaNegocioException;
import com.horneo.backend.repository.IngredienteRepository;
import com.horneo.backend.repository.MateriaPrimaRepository;

@Service
@Transactional(readOnly = true)
public class MateriaPrimaService {

	private final MateriaPrimaRepository materiaPrimaRepository;
	private final IngredienteRepository ingredienteRepository;

	public MateriaPrimaService(MateriaPrimaRepository materiaPrimaRepository,
			IngredienteRepository ingredienteRepository) {
		this.materiaPrimaRepository = materiaPrimaRepository;
		this.ingredienteRepository = ingredienteRepository;
	}

	public List<MateriaPrima> listarActivas() {
		return materiaPrimaRepository.findByActivoTrueOrderByNombreAsc();
	}

	// Como en productos: para poder volver a activarlas y que su nombre no quede ocupado sin que se vea.
	public List<MateriaPrima> listarDesactivadas() {
		return materiaPrimaRepository.findByActivoFalseOrderByNombreAsc();
	}

	public MateriaPrima obtener(Long id) {
		return materiaPrimaRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe la materia prima con id " + id));
	}

	@Transactional
	public MateriaPrima crear(String nombre, Unidad unidad, BigDecimal stockMinimo, BigDecimal precioUnitario) {
		String nombreLimpio = nombre.trim();
		comprobarNombreLibre(nombreLimpio, null);
		MateriaPrima materiaPrima = new MateriaPrima(nombreLimpio, unidad);
		materiaPrima.setStockMinimo(stockMinimo);
		materiaPrima.setPrecioUnitario(precioUnitario);
		return materiaPrimaRepository.save(materiaPrima);
	}

	@Transactional
	public MateriaPrima actualizar(Long id, String nombre, BigDecimal stockMinimo, BigDecimal precioUnitario) {
		MateriaPrima materiaPrima = obtener(id);
		String nombreLimpio = nombre.trim();
		comprobarNombreLibre(nombreLimpio, id);
		materiaPrima.setNombre(nombreLimpio);
		materiaPrima.setStockMinimo(stockMinimo);
		materiaPrima.setPrecioUnitario(precioUnitario);
		return materiaPrima;
	}

	// El nombre no se puede repetir, tampoco con una desactivada; en ese caso se dice dónde encontrarla.
	// idPropio es null al crear; al editar, la que se edita puede conservar su nombre.
	private void comprobarNombreLibre(String nombre, Long idPropio) {
		materiaPrimaRepository.findByNombre(nombre)
				.filter(otra -> !otra.getId().equals(idPropio))
				.ifPresent(otra -> {
					throw new ReglaNegocioException(otra.isActivo()
							? "Ya existe una materia prima llamada " + nombre
							: "Ya existe una materia prima llamada " + nombre
									+ ", pero está desactivada. Puedes activarla desde Materias primas desactivadas.");
				});
	}

	// Vuelve al almacén con el stock, el mínimo y el precio que tenía. No hay nada que comprobar:
	// una materia prima activa que no usa ninguna receta no causa ningún problema.
	@Transactional
	public void activar(Long id) {
		MateriaPrima materiaPrima = obtener(id);
		materiaPrima.setActivo(true);
	}

	@Transactional
	public void desactivar(Long id) {
		MateriaPrima materiaPrima = obtener(id);
		// Si un producto activo la usa, la producción la seguiría gastando, pero ya no saldría en el
		// almacén, así que nadie vería bajar su stock ni registraría entradas para reponerla.
		List<String> productos = ingredienteRepository.findByMateriaPrimaIdAndProductoActivoTrue(id).stream()
				.map(ingrediente -> ingrediente.getProducto().getNombre())
				.sorted()
				.toList();
		if (!productos.isEmpty()) {
			throw new ReglaNegocioException(materiaPrima.getNombre() + " se usa en la receta de "
					+ String.join(", ", productos) + ": quítala de esas recetas antes de desactivarla");
		}
		materiaPrima.setActivo(false);
	}
}
