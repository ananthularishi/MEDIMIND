package com.example.data

import kotlinx.coroutines.flow.Flow

class MedicineRepository(private val medicineDao: MedicineDao) {

    val allMedicines: Flow<List<Medicine>> = medicineDao.getAllMedicines()
    
    val allLogs: Flow<List<MedicationLog>> = medicineDao.getAllLogs()

    suspend fun getMedicineById(id: Int): Medicine? {
        return medicineDao.getMedicineById(id)
    }

    suspend fun insertMedicine(medicine: Medicine): Long {
        return medicineDao.insertMedicine(medicine)
    }

    suspend fun updateMedicine(medicine: Medicine) {
        medicineDao.updateMedicine(medicine)
    }

    suspend fun deleteMedicine(medicine: Medicine) {
        // Also delete associated logs so data stays clean
        medicineDao.deleteLogsForMedicine(medicine.id)
        medicineDao.deleteMedicine(medicine)
    }

    fun getLogsForDate(dateString: String): Flow<List<MedicationLog>> {
        return medicineDao.getLogsForDate(dateString)
    }

    suspend fun insertLog(log: MedicationLog) {
        medicineDao.insertLog(log)
    }
}
