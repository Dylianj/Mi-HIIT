package com.example.data.model

import com.example.R

object RoutineCatalog {

    private val jumpingJacksVariants = VariantDescriptions(
        regression = "Pasos laterales / marcha",
        base = "Jumping Jacks / Skipping base",
        progression = "Mayor cadencia / rodillas altas"
    )

    private val pushUpVariants = VariantDescriptions(
        regression = "Rodillas / inclinadas",
        base = "Flexiones base",
        progression = "Estrictas con pausa abajo"
    )

    private val burpeeVariants = VariantDescriptions(
        regression = "Sin salto caminando",
        base = "Burpee base",
        progression = "Completo con flexión y salto"
    )

    private val pullUpVariants = VariantDescriptions(
        regression = "Negativas 3–5s / retracciones",
        base = "Dominadas base",
        progression = "Rango completo estricto"
    )

    private val dipVariants = VariantDescriptions(
        regression = "Medio recorrido / negativas",
        base = "Fondos base",
        progression = "Profundos inclinados"
    )

    val exGobletSquat = ExerciseDefinition(
        id = "goblet_squat",
        name = "Sentadilla Goblet",
        cue = "Pecho alto, talones firmes y rodillas alineadas."
    )
    val exJumpingJacks = ExerciseDefinition(
        id = "jumping_jacks",
        name = "Jumping Jacks",
        cue = "Ritmo constante y aterrizaje suave.",
        variants = jumpingJacksVariants
    )
    val exBentOverRow = ExerciseDefinition(
        id = "bent_over_row",
        name = "Remo inclinado",
        cue = "Espalda neutra, lleva codos hacia la cadera."
    )
    val exMountainClimbers = ExerciseDefinition(
        id = "mountain_climbers",
        name = "Escaladores",
        cue = "Cadera baja, core compacto y ritmo firme."
    )
    val exKettlebellSwing = ExerciseDefinition(
        id = "kb_swing",
        name = "Swing pesa rusa",
        cue = "Bisagra de cadera explosiva, brazos relajados."
    )
    val exPlank = ExerciseDefinition(
        id = "plank",
        name = "Plancha",
        cue = "Glúteos y abdomen apretados, cuello neutro.",
        isIsometric = true
    )

    val exPauseSquat = ExerciseDefinition(
        id = "pause_squat",
        name = "Sentadilla con pausa",
        cue = "Pausa 1–2s abajo manteniendo tensión."
    )
    val exPushUps = ExerciseDefinition(
        id = "push_ups",
        name = "Flexiones",
        cue = "Cuerpo en bloque, codos a ~45°.",
        variants = pushUpVariants
    )
    val exReverseLunges = ExerciseDefinition(
        id = "reverse_lunges",
        name = "Zancadas atrás",
        cue = "Alterna piernas con tronco vertical."
    )
    val exBurpees = ExerciseDefinition(
        id = "burpees",
        name = "Burpees",
        cue = "Controla la bajada y extiende cadera arriba.",
        variants = burpeeVariants
    )
    val exSkipping = ExerciseDefinition(
        id = "skipping",
        name = "Skipping / Jumping Jacks",
        cue = "Alterna intensidad alta con marcha fluida.",
        variants = jumpingJacksVariants
    )

    val exNeutralPullUps = ExerciseDefinition(
        id = "pull_ups_neutral",
        name = "Dominadas neutras",
        cue = "Agarre neutro, inicia deprimiendo escápulas.",
        isBarMovement = true,
        targetRepsHint = "4–8 reps",
        variants = pullUpVariants
    )
    val exPronatedPullUps = ExerciseDefinition(
        id = "pull_ups_pronated",
        name = "Dominadas pronas",
        cue = "Sube el pecho hacia la barra sin balanceo.",
        isBarMovement = true,
        targetRepsHint = "3–6 reps",
        variants = pullUpVariants
    )
    val exDeadHang = ExerciseDefinition(
        id = "dead_hang",
        name = "Dead Hang",
        cue = "Agarre firme, respiración nasal profunda.",
        isIsometric = true,
        isBarMovement = true,
        targetRepsHint = "20–30s"
    )
    val exDips = ExerciseDefinition(
        id = "bar_dips",
        name = "Fondos paralelas",
        cue = "Hombros abajo, bloquea arriba con control.",
        isBarMovement = true,
        targetRepsHint = "6–10 reps",
        variants = dipVariants
    )
    val exKneeRaises = ExerciseDefinition(
        id = "knee_raises",
        name = "Elevaciones de rodillas",
        cue = "Eleva pelvis al final, evita columpio.",
        isBarMovement = true,
        targetRepsHint = "10–15 reps"
    )
    val exTuckHold = ExerciseDefinition(
        id = "tuck_hold",
        name = "Tuck Hold",
        cue = "Rodillas al pecho, empuje activo hacia abajo.",
        isIsometric = true,
        isBarMovement = true,
        targetRepsHint = "15–25s"
    )

    val allRoutines: List<RoutineDefinition> = listOf(
        RoutineDefinition(
            type = RoutineType.MIXED_EQUIPMENT,
            bannerRes = R.drawable.img_routine_mixed,
            supportsMachineResistance = true,
            blockSummaries = listOf(
                RoutineBlockSummary(
                    title = "Calentamiento",
                    durationLabel = "5 min",
                    detail = "3m máquina suave + 2m movilidad articular",
                    phase = TimerPhase.WARMUP
                ),
                RoutineBlockSummary(
                    title = "Bloque 1 · Fuerza / Metabólico",
                    durationLabel = "10 min",
                    detail = "2 rondas × 4 ej (35s/25s) + 2m pausa",
                    phase = TimerPhase.WORK
                ),
                RoutineBlockSummary(
                    title = "Bloque 2 · Máquina",
                    durationLabel = "8 min",
                    detail = "16 intervalos 30s (8 intensos / 8 recup. activa)",
                    phase = TimerPhase.ACTIVE_RECOVERY
                ),
                RoutineBlockSummary(
                    title = "Finisher",
                    durationLabel = "3 min",
                    detail = "2 rondas × 2 ej (30s/15s): Swing + Plancha",
                    phase = TimerPhase.WORK
                ),
                RoutineBlockSummary(
                    title = "Calma",
                    durationLabel = "4 min",
                    detail = "2m descarga + 2m estiramientos (20–30s/zona)",
                    phase = TimerPhase.COOLDOWN
                )
            ),
            customizableExercises = listOf(exJumpingJacks)
        ),
        RoutineDefinition(
            type = RoutineType.BODYWEIGHT_HOME,
            bannerRes = R.drawable.img_routine_bodyweight,
            blockSummaries = listOf(
                RoutineBlockSummary(
                    title = "Calentamiento",
                    durationLabel = "5 min",
                    detail = "3m cardio en sitio + 2m movilidad",
                    phase = TimerPhase.WARMUP
                ),
                RoutineBlockSummary(
                    title = "Bloque 1 · Circuito",
                    durationLabel = "10 min",
                    detail = "2 rondas × 4 ej (35s/25s) + 2m pausa",
                    phase = TimerPhase.WORK
                ),
                RoutineBlockSummary(
                    title = "Bloque 2 · Cardio en sitio",
                    durationLabel = "8 min",
                    detail = "16 intervalos 30s (Skipping / marcha suave)",
                    phase = TimerPhase.ACTIVE_RECOVERY
                ),
                RoutineBlockSummary(
                    title = "Finisher",
                    durationLabel = "3 min",
                    detail = "2 rondas × 2 ej (30s/15s): Burpees + Plancha",
                    phase = TimerPhase.WORK
                ),
                RoutineBlockSummary(
                    title = "Calma",
                    durationLabel = "4 min",
                    detail = "2m caminata suave + 2m estiramientos",
                    phase = TimerPhase.COOLDOWN
                )
            ),
            customizableExercises = listOf(exPushUps, exSkipping, exBurpees)
        ),
        RoutineDefinition(
            type = RoutineType.MULTIFUNCTION_BAR,
            bannerRes = R.drawable.img_routine_bar,
            supportsBarMode = true,
            blockSummaries = listOf(
                RoutineBlockSummary(
                    title = "Calentamiento",
                    durationLabel = "5 min",
                    detail = "Hombros/muñecas, flexiones inclinadas y colgado pasivo",
                    phase = TimerPhase.WARMUP
                ),
                RoutineBlockSummary(
                    title = "Bloque 1 · Posición 1 Tirón",
                    durationLabel = "10 min",
                    detail = "3 rondas: Dominadas neutras, pronas y Dead Hang",
                    phase = TimerPhase.WORK
                ),
                RoutineBlockSummary(
                    title = "Transición Hardware",
                    durationLabel = "2 min",
                    detail = "Voltea la barra a Posición 2, verifica anclaje e hidrátate",
                    phase = TimerPhase.BLOCK_TRANSITION
                ),
                RoutineBlockSummary(
                    title = "Bloque 2 · Posición 2 Empuje/Core",
                    durationLabel = "10 min",
                    detail = "3 rondas: Fondos, elevaciones de rodillas y Tuck Hold",
                    phase = TimerPhase.WORK
                ),
                RoutineBlockSummary(
                    title = "Calma",
                    durationLabel = "3 min",
                    detail = "Estiramiento pecho, dorsales, tríceps y antebrazos",
                    phase = TimerPhase.COOLDOWN
                )
            ),
            customizableExercises = listOf(exNeutralPullUps, exPronatedPullUps, exDips)
        )
    )

    fun getRoutine(type: RoutineType): RoutineDefinition =
        allRoutines.first { it.type == type }

    fun defaultVariants(): Map<String, VariantLevel> = mapOf(
        exJumpingJacks.id to VariantLevel.BASE,
        exSkipping.id to VariantLevel.BASE,
        exPushUps.id to VariantLevel.BASE,
        exBurpees.id to VariantLevel.BASE,
        exNeutralPullUps.id to VariantLevel.BASE,
        exPronatedPullUps.id to VariantLevel.BASE,
        exDips.id to VariantLevel.BASE
    )

    fun buildSteps(
        type: RoutineType,
        variants: Map<String, VariantLevel>,
        barMode: BarBlockMode = BarBlockMode.REPS_AUTO_REST,
        machineResistance: String = ""
    ): List<TimerStep> = when (type) {
        RoutineType.MIXED_EQUIPMENT -> buildMixedSteps(variants, machineResistance)
        RoutineType.BODYWEIGHT_HOME -> buildBodyweightSteps(variants)
        RoutineType.MULTIFUNCTION_BAR -> buildBarSteps(variants, barMode)
        RoutineType.CUSTOM -> emptyList()
    }

    private fun buildMixedSteps(
        variants: Map<String, VariantLevel>,
        machineResistance: String
    ): List<TimerStep> {
        val steps = mutableListOf<TimerStep>()
        fun add(step: TimerStep) {
            steps.add(step.copy(index = steps.size))
        }

        // Calentamiento (5m = 300s)
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "warmup_machine",
                exerciseName = "Máquina suave",
                instruction = "Cadencia progresiva para elevar pulsaciones sin fatiga.",
                phase = TimerPhase.WARMUP,
                durationSec = 180,
                progressBadge = "Calentamiento 1/2"
            )
        )
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "warmup_mobility",
                exerciseName = "Movilidad articular",
                instruction = "Hombros, cadera, tobillos y rotaciones torácicas.",
                phase = TimerPhase.WARMUP,
                durationSec = 120,
                progressBadge = "Calentamiento 2/2"
            )
        )

        // Bloque 1 (10m = 600s): 2 rondas × 4 ej (35s/25s) + 2m pausa
        val block1Exercises = listOf(exGobletSquat, exJumpingJacks, exBentOverRow, exMountainClimbers)
        for (round in 1..2) {
            block1Exercises.forEachIndexed { idx, ex ->
                val variant = variants[ex.id] ?: VariantLevel.BASE
                val cue = ex.variants?.textFor(variant)?.let { "$it · ${ex.cue}" } ?: ex.cue
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Bloque 1 · Circuito",
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        instruction = cue,
                        phase = TimerPhase.WORK,
                        durationSec = 35,
                        progressBadge = "Ronda $round/2 · Ej. ${idx + 1}/4",
                        roundLabel = "Ronda $round/2",
                        recordLogOnComplete = true
                    )
                )
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Bloque 1 · Circuito",
                        exerciseId = "${ex.id}_rest",
                        exerciseName = "Descanso",
                        instruction = "Prepara la siguiente estación y controla la respiración.",
                        phase = TimerPhase.REST,
                        durationSec = 25,
                        progressBadge = "Ronda $round/2 · Descanso"
                    )
                )
            }
        }
        add(
            TimerStep(
                index = 0,
                blockTitle = "Transición a Máquina",
                exerciseId = "block1_to_2_rest",
                exerciseName = "Pausa de bloque",
                instruction = if (machineResistance.isNotBlank()) {
                    "Hidrátate y ajusta máquina ($machineResistance)."
                } else {
                    "Hidrátate y prepara resistencia o inclinación 3–5%."
                },
                phase = TimerPhase.BLOCK_TRANSITION,
                durationSec = 120,
                progressBadge = "Pausa 2 min"
            )
        )

        // Bloque 2 Máquina (8m = 480s): 16 intervalos × 30s
        val resNote = if (machineResistance.isNotBlank()) " · Ajuste: $machineResistance" else " · Inclinación 3–5%"
        for (interval in 1..16) {
            val isIntense = interval % 2 == 1
            add(
                TimerStep(
                    index = 0,
                    blockTitle = "Bloque 2 · Máquina",
                    exerciseId = if (isIntense) "machine_intense" else "machine_recovery",
                    exerciseName = if (isIntense) "Máquina — Intenso" else "Máquina — Recup. activa",
                    instruction = if (isIntense) {
                        "Esfuerzo alto controlado (RPE 8)$resNote"
                    } else {
                        "Baja intensidad sin detenerte para recuperar aire."
                    },
                    phase = if (isIntense) TimerPhase.WORK else TimerPhase.ACTIVE_RECOVERY,
                    durationSec = 30,
                    isMachineInterval = true,
                    progressBadge = "Intervalo $interval/16 — ${if (isIntense) "Intenso" else "Recup. activa"}",
                    intervalIndex = interval,
                    intervalTotal = 16,
                    recordLogOnComplete = interval == 16
                )
            )
        }

        // Finisher (3m = 180s): 2 rondas × 2 ej (30s/15s)
        val finisherExercises = listOf(exKettlebellSwing, exPlank)
        for (round in 1..2) {
            finisherExercises.forEachIndexed { idx, ex ->
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Finisher",
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        instruction = ex.cue,
                        phase = TimerPhase.WORK,
                        durationSec = 30,
                        isIsometric = ex.isIsometric,
                        progressBadge = "Finisher $round/2 · Ej. ${idx + 1}/2",
                        roundLabel = "Ronda $round/2",
                        recordLogOnComplete = true
                    )
                )
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Finisher",
                        exerciseId = "${ex.id}_rest",
                        exerciseName = "Transición rápida",
                        instruction = "Sacude tensión y cambia de posición.",
                        phase = TimerPhase.REST,
                        durationSec = 15,
                        progressBadge = "Finisher $round/2 · Descanso"
                    )
                )
            }
        }

        // Calma (4m = 240s)
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calma",
                exerciseId = "cooldown_walk",
                exerciseName = "Descarga suave",
                instruction = "Baja pulsaciones caminando o pedalando muy suave.",
                phase = TimerPhase.COOLDOWN,
                durationSec = 120,
                progressBadge = "Calma 1/2"
            )
        )
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calma",
                exerciseId = "cooldown_stretch",
                exerciseName = "Estiramientos (20–30s/zona)",
                instruction = "Cuádriceps, isquios, espalda media y flexores de cadera.",
                phase = TimerPhase.COOLDOWN,
                durationSec = 120,
                progressBadge = "Calma 2/2"
            )
        )

        return steps
    }

    private fun buildBodyweightSteps(variants: Map<String, VariantLevel>): List<TimerStep> {
        val steps = mutableListOf<TimerStep>()
        fun add(step: TimerStep) {
            steps.add(step.copy(index = steps.size))
        }

        // Calentamiento (5m = 300s)
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "home_warmup_cardio",
                exerciseName = "Cardio suave en sitio",
                instruction = "Trote suave, talones atrás y pasos laterales.",
                phase = TimerPhase.WARMUP,
                durationSec = 180,
                progressBadge = "Calentamiento 1/2"
            )
        )
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "home_warmup_mobility",
                exerciseName = "Movilidad articular",
                instruction = "Muñecas, hombros, cadera y columna.",
                phase = TimerPhase.WARMUP,
                durationSec = 120,
                progressBadge = "Calentamiento 2/2"
            )
        )

        // Bloque 1 (10m = 600s)
        val block1Exercises = listOf(exPauseSquat, exPushUps, exReverseLunges, exMountainClimbers)
        for (round in 1..2) {
            block1Exercises.forEachIndexed { idx, ex ->
                val variant = variants[ex.id] ?: VariantLevel.BASE
                val cue = ex.variants?.textFor(variant)?.let { "$it · ${ex.cue}" } ?: ex.cue
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Bloque 1 · Circuito",
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        instruction = cue,
                        phase = TimerPhase.WORK,
                        durationSec = 35,
                        progressBadge = "Ronda $round/2 · Ej. ${idx + 1}/4",
                        roundLabel = "Ronda $round/2",
                        recordLogOnComplete = true
                    )
                )
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Bloque 1 · Circuito",
                        exerciseId = "${ex.id}_rest",
                        exerciseName = "Descanso",
                        instruction = "Suelta brazos y respira profundo por la nariz.",
                        phase = TimerPhase.REST,
                        durationSec = 25,
                        progressBadge = "Ronda $round/2 · Descanso"
                    )
                )
            }
        }
        add(
            TimerStep(
                index = 0,
                blockTitle = "Transición a Cardio",
                exerciseId = "home_block1_to_2",
                exerciseName = "Pausa de bloque",
                instruction = "Toma un sorbo de agua y despeja tu espacio.",
                phase = TimerPhase.BLOCK_TRANSITION,
                durationSec = 120,
                progressBadge = "Pausa 2 min"
            )
        )

        // Bloque 2 (8m = 480s): 16 intervalos × 30s
        val skipVariant = variants[exSkipping.id] ?: VariantLevel.BASE
        val skipCue = exSkipping.variants?.textFor(skipVariant) ?: exSkipping.cue
        for (interval in 1..16) {
            val isIntense = interval % 2 == 1
            add(
                TimerStep(
                    index = 0,
                    blockTitle = "Bloque 2 · Cardio en sitio",
                    exerciseId = if (isIntense) exSkipping.id else "marcha_suave",
                    exerciseName = if (isIntense) "Skipping / Jumping Jacks" else "Marcha suave",
                    instruction = if (isIntense) {
                        "$skipCue · Mantén postura erguida."
                    } else {
                        "Camina en el sitio recuperando el control respiratorio."
                    },
                    phase = if (isIntense) TimerPhase.WORK else TimerPhase.ACTIVE_RECOVERY,
                    durationSec = 30,
                    progressBadge = "Intervalo $interval/16 — ${if (isIntense) "Intenso" else "Marcha suave"}",
                    intervalIndex = interval,
                    intervalTotal = 16,
                    recordLogOnComplete = interval == 16
                )
            )
        }

        // Finisher (3m = 180s)
        val finisherExercises = listOf(exBurpees, exPlank)
        for (round in 1..2) {
            finisherExercises.forEachIndexed { idx, ex ->
                val variant = variants[ex.id] ?: VariantLevel.BASE
                val cue = ex.variants?.textFor(variant)?.let { "$it · ${ex.cue}" } ?: ex.cue
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Finisher",
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        instruction = cue,
                        phase = TimerPhase.WORK,
                        durationSec = 30,
                        isIsometric = ex.isIsometric,
                        progressBadge = "Finisher $round/2 · Ej. ${idx + 1}/2",
                        roundLabel = "Ronda $round/2",
                        recordLogOnComplete = true
                    )
                )
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = "Finisher",
                        exerciseId = "${ex.id}_rest",
                        exerciseName = "Transición rápida",
                        instruction = "Prepara la siguiente serie.",
                        phase = TimerPhase.REST,
                        durationSec = 15,
                        progressBadge = "Finisher $round/2 · Descanso"
                    )
                )
            }
        }

        // Calma (4m = 240s)
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calma",
                exerciseId = "home_cooldown_walk",
                exerciseName = "Caminata suave",
                instruction = "Camina por la sala exhalando largo.",
                phase = TimerPhase.COOLDOWN,
                durationSec = 120,
                progressBadge = "Calma 1/2"
            )
        )
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calma",
                exerciseId = "home_cooldown_stretch",
                exerciseName = "Estiramientos",
                instruction = "Pecho, glúteos, isquios y zona lumbar (20–30s/zona).",
                phase = TimerPhase.COOLDOWN,
                durationSec = 120,
                progressBadge = "Calma 2/2"
            )
        )

        return steps
    }

    private fun buildBarSteps(
        variants: Map<String, VariantLevel>,
        barMode: BarBlockMode
    ): List<TimerStep> {
        val steps = mutableListOf<TimerStep>()
        fun add(step: TimerStep) {
            steps.add(step.copy(index = steps.size))
        }

        // Calentamiento (5m = 300s)
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "bar_warmup_mobility",
                exerciseName = "Movilidad hombros y muñecas",
                instruction = "Círculos amplios, retracciones escapulares y apertura de muñecas.",
                phase = TimerPhase.WARMUP,
                durationSec = 120,
                progressBadge = "Calentamiento 1/3"
            )
        )
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "bar_warmup_pushups",
                exerciseName = "Flexiones inclinadas",
                instruction = "Activación suave de empuje y core sin llegar a fatiga.",
                phase = TimerPhase.WARMUP,
                durationSec = 100,
                progressBadge = "Calentamiento 2/3"
            )
        )
        add(
            TimerStep(
                index = 0,
                blockTitle = "Calentamiento",
                exerciseId = "bar_warmup_hang",
                exerciseName = "Colgado pasivo",
                instruction = "Series cortas de 15–20s para descomprimir columna y activar agarre.",
                phase = TimerPhase.WARMUP,
                durationSec = 80,
                isIsometric = true,
                isBarMovement = true,
                progressBadge = "Calentamiento 3/3"
            )
        )

        // Bloque 1 — Posición 1 Tirón (10m = 600s en HIIT)
        val pullExercises = listOf(exNeutralPullUps, exPronatedPullUps, exDeadHang)
        appendBarBlock(
            target = steps,
            blockTitle = "Bloque 1 · Posición 1 Tirón",
            exercises = pullExercises,
            variants = variants,
            barMode = barMode,
            isFirstBlock = true
        )

        // Transición Hardware (2m = 120s)
        add(
            TimerStep(
                index = 0,
                blockTitle = "Transición Hardware",
                exerciseId = "hardware_swap_pos2",
                exerciseName = "Voltear barra a Posición 2",
                instruction = "Único cambio físico: invierte la barra, verifica anclajes y toma agua.",
                phase = TimerPhase.BLOCK_TRANSITION,
                durationSec = 120,
                isHardwareSwap = true,
                progressBadge = "Cambio físico · 2 min"
            )
        )

        // Bloque 2 — Posición 2 Empuje/Core (10m = 600s en HIIT)
        val pushCoreExercises = listOf(exDips, exKneeRaises, exTuckHold)
        appendBarBlock(
            target = steps,
            blockTitle = "Bloque 2 · Posición 2 Empuje/Core",
            exercises = pushCoreExercises,
            variants = variants,
            barMode = barMode,
            isFirstBlock = false
        )

        // Calma (3m = 180s)
        val stretches = listOf(
            "Estiramiento pecho" to "Abre pectorales con brazo apoyado en marco o pared.",
            "Estiramiento dorsales" to "Estira dorsales buscando longitud en ambos costados.",
            "Estiramiento tríceps" to "Lleva el codo atrás manteniendo costillas abajo.",
            "Estiramiento antebrazos" to "Extiende muñeca suave para descargar el agarre."
        )
        stretches.forEachIndexed { idx, (name, cue) ->
            add(
                TimerStep(
                    index = 0,
                    blockTitle = "Calma",
                    exerciseId = "bar_stretch_$idx",
                    exerciseName = name,
                    instruction = cue,
                    phase = TimerPhase.COOLDOWN,
                    durationSec = 45,
                    progressBadge = "Calma ${idx + 1}/4"
                )
            )
        }

        return steps
    }

    private fun appendBarBlock(
        target: MutableList<TimerStep>,
        blockTitle: String,
        exercises: List<ExerciseDefinition>,
        variants: Map<String, VariantLevel>,
        barMode: BarBlockMode,
        isFirstBlock: Boolean
    ) {
        fun add(step: TimerStep) {
            target.add(step.copy(index = target.size))
        }

        for (round in 1..3) {
            exercises.forEachIndexed { idx, ex ->
                val variant = variants[ex.id] ?: VariantLevel.BASE
                val cueBase = ex.variants?.textFor(variant)?.let { "$it · ${ex.cue}" } ?: ex.cue
                val hint = ex.targetRepsHint?.let { "Objetivo: $it" }
                val isRepMode = barMode == BarBlockMode.REPS_AUTO_REST && !ex.isIsometric
                val duration = when {
                    isRepMode -> 0
                    ex.isIsometric && ex.id == exDeadHang.id -> 30
                    ex.isIsometric && ex.id == exTuckHold.id -> 25
                    else -> 35
                }
                val restSec = when {
                    barMode == BarBlockMode.REPS_AUTO_REST -> 60
                    ex.isIsometric && ex.id == exDeadHang.id -> 30
                    ex.isIsometric && ex.id == exTuckHold.id -> 35
                    else -> 25
                }

                add(
                    TimerStep(
                        index = 0,
                        blockTitle = blockTitle,
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        instruction = if (hint != null) "$hint — $cueBase" else cueBase,
                        phase = TimerPhase.WORK,
                        durationSec = duration,
                        isRepBased = isRepMode,
                        isIsometric = ex.isIsometric,
                        isBarMovement = true,
                        targetRepsHint = ex.targetRepsHint,
                        progressBadge = "Ronda $round/3 · ${ex.name}",
                        roundLabel = "Ronda $round/3",
                        recordLogOnComplete = true
                    )
                )

                val isLastStepOfBlock = round == 3 && idx == exercises.lastIndex
                val actualRest = if (isLastStepOfBlock && barMode == BarBlockMode.HIIT_35_25) {
                    if (isFirstBlock) 90 else 95
                } else {
                    restSec
                }
                add(
                    TimerStep(
                        index = 0,
                        blockTitle = blockTitle,
                        exerciseId = "${ex.id}_rest",
                        exerciseName = if (barMode == BarBlockMode.REPS_AUTO_REST) "Descanso 60s" else "Descanso",
                        instruction = if (isLastStepOfBlock) {
                            "Cierre del bloque. Suelta antebrazos y respira."
                        } else {
                            "Sacude brazos y prepárate para la siguiente serie."
                        },
                        phase = TimerPhase.REST,
                        durationSec = actualRest,
                        progressBadge = "Ronda $round/3 · Descanso"
                    )
                )
            }
        }
    }
}
