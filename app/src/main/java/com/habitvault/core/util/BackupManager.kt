package com.habitvault.core.util

import com.habitvault.core.domain.model.*
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.GoalRepository
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.core.domain.repository.JournalRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    private val habitRepository: HabitRepository,
    private val completionRepository: CompletionRepository,
    private val goalRepository: GoalRepository,
    private val journalRepository: JournalRepository,
) {
    suspend fun exportToJson(): String {
        val habits = habitRepository.getAllHabitsList()
        val completions = completionRepository.getAllCompletions().first()
        val goals = goalRepository.getActiveGoals().first()
        val journals = journalRepository.getAllEntries().first()

        val root = JSONObject()
        root.put("schemaVersion", 2)
        root.put("exportedAt", LocalDateTime.now().toString())
        root.put("app", "Dayforge")
        root.put("version", "1.0.0")

        val habitsArray = JSONArray()
        habits.forEach { habit ->
            val obj = JSONObject()
            obj.put("id", habit.id)
            obj.put("name", habit.name)
            obj.put("createdAt", habit.createdAt.toString())
            habitsArray.put(obj)
        }
        root.put("habits", habitsArray)

        val completionsArray = JSONArray()
        completions.forEach { completion ->
            val obj = JSONObject()
            obj.put("id", completion.id)
            obj.put("habitId", completion.habitId)
            obj.put("date", completion.date.toString())
            obj.put("status", completion.status.name)
            completionsArray.put(obj)
        }
        root.put("completions", completionsArray)

        val goalsArray = JSONArray()
        goals.forEach { goal ->
            val obj = JSONObject()
            obj.put("id", goal.id)
            obj.put("title", goal.title)
            goalsArray.put(obj)
        }
        root.put("goals", goalsArray)
        
        val journalsArray = JSONArray()
        journals.forEach { journal ->
            val obj = JSONObject()
            obj.put("id", journal.id)
            obj.put("content", journal.content)
            journalsArray.put(obj)
        }
        root.put("journals", journalsArray)

        return root.toString()
    }

    suspend fun importFromJson(json: String): ImportResult {
        return try {
            val root = JSONObject(json)
            val schemaVersion = root.optInt("schemaVersion", -1)
            if (schemaVersion > 2) {
                return ImportResult.Error("Unsupported backup schema version.")
            }
            val appName = root.optString("app", "")
            if (appName.isNotBlank() && appName != "Dayforge" && appName != "HabitVault") {
                // Warning/Log, but allow if schema is valid
            }

            var habitsImported = 0
            var completionsImported = 0

            val existingHabits = habitRepository.getAllHabitsList()
            val existingHabitIds = existingHabits.map { it.id }.toSet()
            
            val existingCompletions = completionRepository.getAllCompletions().first()
            val existingCompletionIds = existingCompletions.map { it.id }.toSet()
            val existingCompletionKeys = existingCompletions.map { "${it.habitId}_${it.date}" }.toSet()

            val habitsArray = root.optJSONArray("habits")
            if (habitsArray != null) {
                for (i in 0 until habitsArray.length()) {
                    val habitObj = habitsArray.optJSONObject(i) ?: continue
                    val id = habitObj.optString("id")
                    val name = habitObj.optString("name")
                    val createdAtStr = habitObj.optString("createdAt")
                    
                    if (id.isNullOrBlank() || name.isNullOrBlank() || createdAtStr.isNullOrBlank()) continue
                    
                    if (existingHabitIds.contains(id)) {
                        continue
                    }
                    
                    val createdAt = try { 
                        LocalDateTime.parse(createdAtStr) 
                    } catch(e: Exception) { 
                        LocalDateTime.now() 
                    }

                    val habit = Habit(
                        id = id,
                        name = name,
                        createdAt = createdAt,
                        frequency = Frequency.default()
                    )
                    habitRepository.insertHabit(habit)
                    habitsImported++
                }
            }

            val completionsArray = root.optJSONArray("completions")
            if (completionsArray != null) {
                for (i in 0 until completionsArray.length()) {
                    val compObj = completionsArray.optJSONObject(i) ?: continue
                    val id = compObj.optString("id")
                    val habitId = compObj.optString("habitId")
                    val dateStr = compObj.optString("date")
                    val statusStr = compObj.optString("status")
                    
                    if (id.isNullOrBlank() || habitId.isNullOrBlank() || dateStr.isNullOrBlank()) continue
                    
                    val date = try {
                        LocalDate.parse(dateStr)
                    } catch(e: Exception) {
                        continue
                    }
                    
                    val key = "${habitId}_${date}"
                    if (existingCompletionIds.contains(id) || existingCompletionKeys.contains(key)) {
                        continue
                    }
                    
                    val status = try {
                        CompletionStatus.valueOf(statusStr)
                    } catch(e: Exception) {
                        CompletionStatus.COMPLETED
                    }

                    val completion = Completion(
                        id = id,
                        habitId = habitId,
                        date = date,
                        status = status
                    )
                    completionRepository.insertCompletion(completion)
                    completionsImported++
                }
            }

            ImportResult.Success(habitsImported, completionsImported)
        } catch (e: JSONException) {
            ImportResult.Error("Invalid JSON syntax: ${e.localizedMessage}")
        } catch (e: Exception) {
            ImportResult.Error("Invalid JSON syntax: ${e.localizedMessage}")
        }
    }
}

data class BackupData(
    val schemaVersion: Int = 1,
    val exportedAt: String,
    val app: String = "HabitVault",
    val version: String = "1.0.0",
    val habits: List<HabitBackup> = emptyList(),
    val completions: List<CompletionBackup> = emptyList(),
    val goals: List<GoalBackup> = emptyList(),
    val journals: List<JournalBackup> = emptyList(),
)

data class HabitBackup(val id: String, val name: String, val createdAt: String)
data class CompletionBackup(val id: String, val habitId: String, val date: String, val status: String)
data class GoalBackup(val id: String, val title: String)
data class JournalBackup(val id: String, val content: String)

sealed class ImportResult {
    data class Success(val habitsImported: Int, val completionsImported: Int) : ImportResult()
    data class Error(val message: String) : ImportResult()
}
