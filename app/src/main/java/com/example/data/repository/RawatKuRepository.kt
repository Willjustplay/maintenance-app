package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.local.RawatKuDao
import com.example.data.model.BillDebtEntity
import com.example.data.model.BillDebtType
import com.example.data.model.BillPaymentEntity
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentEntity
import com.example.data.model.MaintenanceTaskEntity
import com.example.data.model.ServiceLogEntity
import com.example.domain.DAY_MILLIS
import com.example.domain.HouseholdConfig
import com.example.domain.advanceDueDateByMonths
import com.example.domain.yearMonthFromMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

class RawatKuRepository(
    private val dao: RawatKuDao,
    private val appContext: Context
) {
    val equipmentFlow: Flow<List<EquipmentEntity>> = dao.observeAllEquipment()
    val tasksFlow: Flow<List<MaintenanceTaskEntity>> = dao.observeAllTasks()
    val serviceLogsFlow: Flow<List<ServiceLogEntity>> = dao.observeAllServiceLogs()
    val billDebtsFlow: Flow<List<BillDebtEntity>> = dao.observeAllBillDebts()
    val billPaymentsFlow: Flow<List<BillPaymentEntity>> = dao.observeAllBillPayments()
    val settingsFlow: Flow<HouseholdConfig> = dao.observeSettings().map { HouseholdConfig.fromEntity(it) }

    suspend fun ensureDefaultSettings() {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(HouseholdConfig().toEntity())
        }
    }

    suspend fun saveSettings(config: HouseholdConfig) {
        dao.upsertSettings(config.toEntity())
    }

    suspend fun addEquipmentWithInitialTask(
        name: String,
        category: EquipmentCategory,
        brandOrLocation: String,
        currentOdometerKm: Int?,
        notes: String,
        initialTaskTitle: String?,
        initialIntervalDays: Int?,
        initialIntervalKm: Int?,
        initialNextDueMillis: Long?,
        initialEstimatedCost: Long,
        initialReminderDays: Int
    ): Long {
        val equipmentId = dao.insertEquipment(
            EquipmentEntity(
                name = name.trim(),
                category = category.id,
                brandOrLocation = brandOrLocation.trim(),
                currentOdometerKm = currentOdometerKm,
                notes = notes.trim()
            )
        )
        if (!initialTaskTitle.isNullOrBlank() && initialIntervalDays != null && initialIntervalDays > 0 && initialNextDueMillis != null) {
            val nextDueKm = if (currentOdometerKm != null && initialIntervalKm != null && initialIntervalKm > 0) {
                currentOdometerKm + initialIntervalKm
            } else null
            dao.insertTask(
                MaintenanceTaskEntity(
                    equipmentId = equipmentId,
                    title = initialTaskTitle.trim(),
                    intervalDays = initialIntervalDays,
                    intervalKm = initialIntervalKm?.takeIf { it > 0 },
                    lastServiceDateMillis = null,
                    nextDueDateMillis = initialNextDueMillis,
                    nextDueKm = nextDueKm,
                    estimatedCost = initialEstimatedCost.coerceAtLeast(0L),
                    reminderDaysBefore = initialReminderDays.coerceIn(0, 30)
                )
            )
        }
        return equipmentId
    }

    suspend fun updateEquipment(equipment: EquipmentEntity) {
        dao.updateEquipment(equipment)
    }

    suspend fun deleteEquipment(equipment: EquipmentEntity) {
        dao.deleteEquipment(equipment)
    }

    suspend fun addOrUpdateTask(task: MaintenanceTaskEntity): Long {
        return dao.insertTask(task)
    }

    suspend fun deleteTask(task: MaintenanceTaskEntity) {
        dao.deleteTask(task)
    }

    suspend fun updateTaskCalendarEventId(taskId: Long, eventId: Long?) {
        dao.updateTaskCalendarEventId(taskId, eventId)
    }

    suspend fun recordServiceCompletion(
        equipment: EquipmentEntity,
        task: MaintenanceTaskEntity?,
        taskTitle: String,
        serviceDateMillis: Long,
        cost: Long,
        odometerKm: Int?,
        notes: String,
        receiptImagePath: String?,
        performedByName: String
    ) {
        val log = ServiceLogEntity(
            equipmentId = equipment.id,
            taskId = task?.id,
            equipmentName = equipment.name,
            taskTitle = taskTitle.trim().ifBlank { task?.title ?: "Servis Rutin" },
            category = equipment.category,
            serviceDateMillis = serviceDateMillis,
            yearMonth = yearMonthFromMillis(serviceDateMillis),
            cost = cost.coerceAtLeast(0L),
            odometerKm = odometerKm,
            notes = notes.trim(),
            receiptImagePath = receiptImagePath,
            performedByName = performedByName.ifBlank { "Saya" }
        )
        dao.insertServiceLog(log)

        // Update equipment odometer if new reading is provided and higher
        val updatedOdometer = when {
            odometerKm == null -> equipment.currentOdometerKm
            equipment.currentOdometerKm == null -> odometerKm
            else -> max(equipment.currentOdometerKm, odometerKm)
        }
        if (updatedOdometer != equipment.currentOdometerKm) {
            dao.updateEquipment(equipment.copy(currentOdometerKm = updatedOdometer))
        }

        // Reschedule linked maintenance task to next interval
        if (task != null) {
            val nextDueMillis = serviceDateMillis + task.intervalDays.toLong() * DAY_MILLIS
            val nextDueKm = if (task.intervalKm != null && task.intervalKm > 0 && odometerKm != null) {
                odometerKm + task.intervalKm
            } else {
                task.nextDueKm
            }
            dao.updateTask(
                task.copy(
                    lastServiceDateMillis = serviceDateMillis,
                    nextDueDateMillis = nextDueMillis,
                    nextDueKm = nextDueKm
                )
            )
        }
    }

    suspend fun deleteServiceLog(log: ServiceLogEntity) {
        log.receiptImagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteServiceLog(log)
    }

    // Bills & Debts
    suspend fun addOrUpdateBillDebt(billDebt: BillDebtEntity): Long {
        return dao.insertBillDebt(billDebt)
    }

    suspend fun deleteBillDebt(billDebt: BillDebtEntity) {
        val payments = dao.getBillPaymentsForDebtOnce(billDebt.id)
        payments.forEach { p ->
            p.receiptImagePath?.let { path -> runCatching { File(path).delete() } }
        }
        dao.deleteBillDebt(billDebt)
    }

    suspend fun setBillDebtPaidOff(billDebt: BillDebtEntity, paidOff: Boolean) {
        dao.updateBillDebt(billDebt.copy(isPaidOff = paidOff))
    }

    suspend fun updateBillCalendarEventId(billDebtId: Long, eventId: Long?) {
        dao.updateBillCalendarEventId(billDebtId, eventId)
    }

    suspend fun recordBillPayment(
        bill: BillDebtEntity,
        paymentDateMillis: Long,
        amount: Long,
        paymentMethod: String,
        notes: String,
        receiptImagePath: String?,
        performedByName: String
    ): BillDebtEntity {
        val safeAmount = amount.coerceAtLeast(0L)
        val existingPayments = dao.getBillPaymentsForDebtOnce(bill.id)
        val nextInstallmentNumber = bill.initialPaidCount.coerceAtLeast(0) + existingPayments.size + 1

        val payment = BillPaymentEntity(
            billDebtId = bill.id,
            billTitle = bill.title,
            billType = bill.type,
            paymentDateMillis = paymentDateMillis,
            yearMonth = yearMonthFromMillis(paymentDateMillis),
            amount = safeAmount,
            installmentNumber = nextInstallmentNumber,
            paymentMethod = paymentMethod.ifBlank { "Transfer" },
            performedByName = performedByName.ifBlank { "Saya" },
            receiptImagePath = receiptImagePath,
            notes = notes.trim()
        )
        dao.insertBillPayment(payment)

        val newTotalPaidAmount = bill.initialPaidAmount.coerceAtLeast(0L) +
            existingPayments.sumOf { it.amount } + safeAmount
        val newTotalPaidCount = nextInstallmentNumber

        val billType = BillDebtType.fromId(bill.type)
        val effectiveTotalTarget: Long? = when (billType) {
            BillDebtType.RECURRING_BILL -> null
            BillDebtType.INSTALLMENT -> bill.totalAmount?.takeIf { it > 0L }
                ?: if (bill.totalInstallments != null && bill.totalInstallments > 0 && bill.installmentAmount > 0L) {
                    bill.installmentAmount * bill.totalInstallments.toLong()
                } else null
            BillDebtType.DEBT -> bill.totalAmount?.takeIf { it > 0L }
        }

        val reachedPaidOff = billType != BillDebtType.RECURRING_BILL && (
            (effectiveTotalTarget != null && newTotalPaidAmount >= effectiveTotalTarget) ||
                (bill.totalInstallments != null && bill.totalInstallments > 0 && newTotalPaidCount >= bill.totalInstallments)
            )

        val updatedNextDueMillis = if (!reachedPaidOff && bill.intervalMonths > 0) {
            val baseDue = bill.nextDueDateMillis ?: paymentDateMillis
            advanceDueDateByMonths(
                baseMillis = baseDue,
                monthsToAdd = bill.intervalMonths,
                preferredDayOfMonth = bill.dueDayOfMonth
            )
        } else {
            bill.nextDueDateMillis
        }

        val updatedBill = bill.copy(
            nextDueDateMillis = updatedNextDueMillis,
            isPaidOff = bill.isPaidOff || reachedPaidOff
        )
        dao.updateBillDebt(updatedBill)
        return updatedBill
    }

    suspend fun deleteBillPayment(payment: BillPaymentEntity) {
        payment.receiptImagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteBillPayment(payment)
        // Re-open paid-off status if debt/installment falls back below target after deletion
        val bill = dao.getBillDebtById(payment.billDebtId) ?: return
        val billType = BillDebtType.fromId(bill.type)
        if (bill.isPaidOff && billType != BillDebtType.RECURRING_BILL) {
            val remainingPayments = dao.getBillPaymentsForDebtOnce(bill.id)
            val paidAmount = bill.initialPaidAmount.coerceAtLeast(0L) + remainingPayments.sumOf { it.amount }
            val paidCount = bill.initialPaidCount.coerceAtLeast(0) + remainingPayments.size
            val targetAmount = bill.totalAmount?.takeIf { it > 0L }
                ?: if (bill.totalInstallments != null && bill.totalInstallments > 0 && bill.installmentAmount > 0L) {
                    bill.installmentAmount * bill.totalInstallments.toLong()
                } else null
            val stillPaidOff = (targetAmount != null && paidAmount >= targetAmount) ||
                (bill.totalInstallments != null && bill.totalInstallments > 0 && paidCount >= bill.totalInstallments)
            if (!stillPaidOff) {
                dao.updateBillDebt(bill.copy(isPaidOff = false))
            }
        }
    }

    suspend fun saveCompressedReceipt(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val receiptsDir = File(appContext.filesDir, "receipts").apply { mkdirs() }
            val inputStream = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val maxDim = 1080
            val scale = minOf(
                1f,
                maxDim.toFloat() / max(original.width, original.height).toFloat()
            )
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            val outFile = File(receiptsDir, "nota_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun exportHouseholdBackupJson(): String = withContext(Dispatchers.IO) {
        val settings = HouseholdConfig.fromEntity(dao.getSettingsOnce())
        val equipment = dao.getAllEquipmentOnce()
        val tasks = dao.getAllTasksOnce()
        val logs = dao.getAllServiceLogsOnce()
        val billDebts = dao.getAllBillDebtsOnce()
        val billPayments = dao.getAllBillPaymentsOnce()

        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("householdName", settings.householdName)
            put("activeMemberName", settings.activeMemberName)
            put("members", JSONArray(settings.members))
            put("monthlyTotalBudget", settings.monthlyTotalBudget)
            val catObj = JSONObject()
            settings.categoryBudgets.forEach { (cat, v) -> catObj.put(cat.id, v) }
            put("categoryBudgets", catObj)
            put("remindersEnabled", settings.remindersEnabled)
            put("reminderDays", JSONArray(settings.reminderDays))
        }
        root.put("settings", settingsObj)

        val eqArr = JSONArray()
        equipment.forEach { eq ->
            eqArr.put(JSONObject().apply {
                put("id", eq.id)
                put("name", eq.name)
                put("category", eq.category)
                put("brandOrLocation", eq.brandOrLocation)
                if (eq.currentOdometerKm != null) put("currentOdometerKm", eq.currentOdometerKm)
                put("notes", eq.notes)
                put("createdAtMillis", eq.createdAtMillis)
            })
        }
        root.put("equipment", eqArr)

        val taskArr = JSONArray()
        tasks.forEach { t ->
            taskArr.put(JSONObject().apply {
                put("id", t.id)
                put("equipmentId", t.equipmentId)
                put("title", t.title)
                put("intervalDays", t.intervalDays)
                if (t.intervalKm != null) put("intervalKm", t.intervalKm)
                if (t.lastServiceDateMillis != null) put("lastServiceDateMillis", t.lastServiceDateMillis)
                put("nextDueDateMillis", t.nextDueDateMillis)
                if (t.nextDueKm != null) put("nextDueKm", t.nextDueKm)
                put("estimatedCost", t.estimatedCost)
                put("reminderDaysBefore", t.reminderDaysBefore)
                put("notes", t.notes)
            })
        }
        root.put("tasks", taskArr)

        val logArr = JSONArray()
        logs.forEach { l ->
            logArr.put(JSONObject().apply {
                put("equipmentId", l.equipmentId)
                if (l.taskId != null) put("taskId", l.taskId)
                put("equipmentName", l.equipmentName)
                put("taskTitle", l.taskTitle)
                put("category", l.category)
                put("serviceDateMillis", l.serviceDateMillis)
                put("yearMonth", l.yearMonth)
                put("cost", l.cost)
                if (l.odometerKm != null) put("odometerKm", l.odometerKm)
                put("notes", l.notes)
                put("performedByName", l.performedByName)
                put("createdAtMillis", l.createdAtMillis)
            })
        }
        root.put("logs", logArr)

        val billArr = JSONArray()
        billDebts.forEach { b ->
            billArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("type", b.type)
                if (b.linkedEquipmentId != null) put("linkedEquipmentId", b.linkedEquipmentId)
                put("creditorOrProvider", b.creditorOrProvider)
                if (b.totalAmount != null) put("totalAmount", b.totalAmount)
                put("installmentAmount", b.installmentAmount)
                if (b.totalInstallments != null) put("totalInstallments", b.totalInstallments)
                put("initialPaidAmount", b.initialPaidAmount)
                put("initialPaidCount", b.initialPaidCount)
                if (b.dueDayOfMonth != null) put("dueDayOfMonth", b.dueDayOfMonth)
                put("intervalMonths", b.intervalMonths)
                if (b.nextDueDateMillis != null) put("nextDueDateMillis", b.nextDueDateMillis)
                put("reminderDaysBefore", b.reminderDaysBefore)
                put("isPaidOff", b.isPaidOff)
                put("notes", b.notes)
                put("createdAtMillis", b.createdAtMillis)
            })
        }
        root.put("billDebts", billArr)

        val billPayArr = JSONArray()
        billPayments.forEach { p ->
            billPayArr.put(JSONObject().apply {
                put("billDebtId", p.billDebtId)
                put("billTitle", p.billTitle)
                put("billType", p.billType)
                put("paymentDateMillis", p.paymentDateMillis)
                put("yearMonth", p.yearMonth)
                put("amount", p.amount)
                if (p.installmentNumber != null) put("installmentNumber", p.installmentNumber)
                put("paymentMethod", p.paymentMethod)
                put("performedByName", p.performedByName)
                put("notes", p.notes)
                put("createdAtMillis", p.createdAtMillis)
            })
        }
        root.put("billPayments", billPayArr)

        root.toString(2)
    }

    suspend fun importHouseholdBackupJson(jsonText: String): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText.trim())
            val settingsObj = root.optJSONObject("settings")
            if (settingsObj != null) {
                val existingSettings = HouseholdConfig.fromEntity(dao.getSettingsOnce())
                val membersArr = settingsObj.optJSONArray("members")
                val members = buildList {
                    if (membersArr != null) {
                        for (i in 0 until membersArr.length()) {
                            val m = membersArr.optString(i).trim()
                            if (m.isNotBlank()) add(m)
                        }
                    }
                }.ifEmpty { listOf("Saya", "Pasangan") }
                val catObj = settingsObj.optJSONObject("categoryBudgets")
                val catBudgets = EquipmentCategory.entries.associateWith { cat ->
                    catObj?.optLong(cat.id, cat.defaultBudgetRp) ?: cat.defaultBudgetRp
                }
                val remArr = settingsObj.optJSONArray("reminderDays")
                val remDays = buildList {
                    if (remArr != null) {
                        for (i in 0 until remArr.length()) {
                            add(remArr.optInt(i))
                        }
                    }
                }.filter { it in 0..30 }.ifEmpty { listOf(7, 3, 1) }

                dao.upsertSettings(
                    HouseholdConfig(
                        householdName = settingsObj.optString("householdName", "Rumah Kami"),
                        activeMemberName = settingsObj.optString("activeMemberName", members.first()),
                        members = members,
                        monthlyTotalBudget = settingsObj.optLong("monthlyTotalBudget", 1_500_000L),
                        categoryBudgets = catBudgets,
                        remindersEnabled = settingsObj.optBoolean("remindersEnabled", true),
                        reminderDays = remDays,
                        calendarAutoSync = existingSettings.calendarAutoSync,
                        selectedCalendarId = existingSettings.selectedCalendarId,
                        selectedCalendarName = existingSettings.selectedCalendarName
                    ).toEntity()
                )
            }

            dao.clearAllBillPayments()
            dao.clearAllBillDebts()
            dao.clearAllLogs()
            dao.clearAllTasks()
            dao.clearAllEquipment()

            val eqIdMap = mutableMapOf<Long, Long>()
            val eqArr = root.optJSONArray("equipment") ?: JSONArray()
            for (i in 0 until eqArr.length()) {
                val obj = eqArr.getJSONObject(i)
                val oldId = obj.optLong("id", i.toLong() + 1L)
                val newId = dao.insertEquipment(
                    EquipmentEntity(
                        name = obj.getString("name"),
                        category = obj.optString("category", EquipmentCategory.OTHER.id),
                        brandOrLocation = obj.optString("brandOrLocation", ""),
                        currentOdometerKm = if (obj.has("currentOdometerKm")) obj.optInt("currentOdometerKm") else null,
                        notes = obj.optString("notes", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
                eqIdMap[oldId] = newId
            }

            val taskIdMap = mutableMapOf<Long, Long>()
            val taskArr = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until taskArr.length()) {
                val obj = taskArr.getJSONObject(i)
                val mappedEqId = eqIdMap[obj.optLong("equipmentId")] ?: continue
                val oldTaskId = obj.optLong("id", i.toLong() + 1L)
                val newTaskId = dao.insertTask(
                    MaintenanceTaskEntity(
                        equipmentId = mappedEqId,
                        title = obj.getString("title"),
                        intervalDays = obj.optInt("intervalDays", 90).coerceAtLeast(1),
                        intervalKm = if (obj.has("intervalKm")) obj.optInt("intervalKm") else null,
                        lastServiceDateMillis = if (obj.has("lastServiceDateMillis")) obj.optLong("lastServiceDateMillis") else null,
                        nextDueDateMillis = obj.getLong("nextDueDateMillis"),
                        nextDueKm = if (obj.has("nextDueKm")) obj.optInt("nextDueKm") else null,
                        estimatedCost = obj.optLong("estimatedCost", 0L),
                        reminderDaysBefore = obj.optInt("reminderDaysBefore", 3),
                        notes = obj.optString("notes", "")
                    )
                )
                taskIdMap[oldTaskId] = newTaskId
            }

            val logArr = root.optJSONArray("logs") ?: JSONArray()
            for (i in 0 until logArr.length()) {
                val obj = logArr.getJSONObject(i)
                val mappedEqId = eqIdMap[obj.optLong("equipmentId")] ?: continue
                val serviceDate = obj.getLong("serviceDateMillis")
                dao.insertServiceLog(
                    ServiceLogEntity(
                        equipmentId = mappedEqId,
                        taskId = if (obj.has("taskId")) taskIdMap[obj.optLong("taskId")] else null,
                        equipmentName = obj.optString("equipmentName", ""),
                        taskTitle = obj.optString("taskTitle", "Servis"),
                        category = obj.optString("category", EquipmentCategory.OTHER.id),
                        serviceDateMillis = serviceDate,
                        yearMonth = obj.optString("yearMonth", yearMonthFromMillis(serviceDate)),
                        cost = obj.optLong("cost", 0L),
                        odometerKm = if (obj.has("odometerKm")) obj.optInt("odometerKm") else null,
                        notes = obj.optString("notes", ""),
                        receiptImagePath = null,
                        performedByName = obj.optString("performedByName", "Saya"),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }

            // V2 optional bills & payments (v1 backups cleanly have empty arrays)
            val billIdMap = mutableMapOf<Long, Long>()
            val billArr = root.optJSONArray("billDebts") ?: JSONArray()
            for (i in 0 until billArr.length()) {
                val obj = billArr.getJSONObject(i)
                val oldBillId = obj.optLong("id", i.toLong() + 1L)
                val mappedEqId = if (obj.has("linkedEquipmentId")) eqIdMap[obj.optLong("linkedEquipmentId")] else null
                val newBillId = dao.insertBillDebt(
                    BillDebtEntity(
                        title = obj.getString("title"),
                        type = obj.optString("type", BillDebtType.RECURRING_BILL.id),
                        linkedEquipmentId = mappedEqId,
                        creditorOrProvider = obj.optString("creditorOrProvider", ""),
                        totalAmount = if (obj.has("totalAmount")) obj.optLong("totalAmount") else null,
                        installmentAmount = obj.optLong("installmentAmount", 0L),
                        totalInstallments = if (obj.has("totalInstallments")) obj.optInt("totalInstallments") else null,
                        initialPaidAmount = obj.optLong("initialPaidAmount", 0L),
                        initialPaidCount = obj.optInt("initialPaidCount", 0),
                        dueDayOfMonth = if (obj.has("dueDayOfMonth")) obj.optInt("dueDayOfMonth") else null,
                        intervalMonths = obj.optInt("intervalMonths", 1),
                        nextDueDateMillis = if (obj.has("nextDueDateMillis")) obj.optLong("nextDueDateMillis") else null,
                        reminderDaysBefore = obj.optInt("reminderDaysBefore", 3),
                        isPaidOff = obj.optBoolean("isPaidOff", false),
                        notes = obj.optString("notes", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
                billIdMap[oldBillId] = newBillId
            }

            val billPayArr = root.optJSONArray("billPayments") ?: JSONArray()
            for (i in 0 until billPayArr.length()) {
                val obj = billPayArr.getJSONObject(i)
                val mappedBillId = billIdMap[obj.optLong("billDebtId")] ?: continue
                val payDate = obj.getLong("paymentDateMillis")
                dao.insertBillPayment(
                    BillPaymentEntity(
                        billDebtId = mappedBillId,
                        billTitle = obj.optString("billTitle", "Tagihan"),
                        billType = obj.optString("billType", BillDebtType.RECURRING_BILL.id),
                        paymentDateMillis = payDate,
                        yearMonth = obj.optString("yearMonth", yearMonthFromMillis(payDate)),
                        amount = obj.optLong("amount", 0L),
                        installmentNumber = if (obj.has("installmentNumber")) obj.optInt("installmentNumber") else null,
                        paymentMethod = obj.optString("paymentMethod", "Transfer"),
                        performedByName = obj.optString("performedByName", "Saya"),
                        receiptImagePath = null,
                        notes = obj.optString("notes", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }

            eqIdMap.size to billIdMap.size
        }
    }
}
