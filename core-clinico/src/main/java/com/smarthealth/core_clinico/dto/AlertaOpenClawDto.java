package com.smarthealth.core_clinico.dto;

import lombok.Data;

@Data
public class AlertaOpenClawDto {
    private String telefono;
    private String gravedad;
    private String resumen_sintomas;
}