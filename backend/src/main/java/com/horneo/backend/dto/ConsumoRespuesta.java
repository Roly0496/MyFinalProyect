package com.horneo.backend.dto;

import java.math.BigDecimal;

import com.horneo.backend.entity.Movimiento;
import com.horneo.backend.entity.Unidad;

// Lo que gastó una producción de una materia prima. Sale de los movimientos que se guardaron al
// producir, no de la receta actual: si la receta cambia después, esto sigue diciendo lo que se gastó.
public record ConsumoRespuesta(
		Long materiaPrimaId,
		String materiaPrima,
		Unidad unidad,
		// En positivo, aunque el movimiento lo guarda en negativo (es stock que sale).
		BigDecimal cantidad) {

	public static ConsumoRespuesta de(Movimiento movimiento) {
		return new ConsumoRespuesta(
				movimiento.getMateriaPrima().getId(),
				movimiento.getMateriaPrima().getNombre(),
				movimiento.getMateriaPrima().getUnidad(),
				movimiento.getCantidad().negate());
	}
}
