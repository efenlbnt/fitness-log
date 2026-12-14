package com.efenlbnt.fitnesslog.data.mapper

import com.efenlbnt.fitnesslog.data.local.entity.HealthSyncQueueEntity
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync

fun HealthSyncQueueEntity.toDomain(): PendingHealthSync = PendingHealthSync(workoutId = workoutId, version = version)
