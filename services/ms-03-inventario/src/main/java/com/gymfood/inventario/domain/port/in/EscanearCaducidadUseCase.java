package com.gymfood.inventario.domain.port.in;

import com.gymfood.inventario.domain.model.ResumenEscaneoCaducidad;

public interface EscanearCaducidadUseCase {

    ResumenEscaneoCaducidad escanearLotesProximosAVencer();
}
