---
name: Historia de Usuario (HU)
about: Plantilla oficial para requerimientos funcionales del proyecto AURA
title: 'HU-XX: [Nombre descriptivo]'
labels: 'enhancement'
---

## 1. Descripción de la Historia (Formato Connextra)
**Como** [rol: Cliente o Proveedor]  
**quiero** [funcionalidad solicitada]  
**para** [beneficio u objetivo de negocio observable]  

---

## 2. Información de Gestión
- **Requisitos Funcionales Asociados:** RF-XX
- **Prioridad (MoSCoW):** Must-Have / Should-Have / Could-Have
- **Estimación:** [Puntos de Historia]
- **Sprint:** Sprint 1

---

## 3. Criterios de Aceptación (Gherkin)

### Escenario 1: Flujo Exitoso
- **Dado que** [contexto inicial del usuario]
- **Cuando** [acción o solicitud al sistema]
- **Entonces** [resultado observable y código HTTP esperado (ej. 200 OK, 201 Created)]

### Escenario 2: Validación de Datos o Error
- **Dado que** [contexto con datos inválidos o faltantes]
- **Cuando** [se envía la solicitud]
- **Entonces** [el sistema rechaza con código 400 Bad Request y mensaje descriptivo]
