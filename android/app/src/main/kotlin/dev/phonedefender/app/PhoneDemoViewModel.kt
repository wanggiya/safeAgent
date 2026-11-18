package dev.phonedefender.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.phonedefender.simulation.*
import dev.phonedefender.storage.RoomWorkflowStore
import dev.phonedefender.storage.WorkflowDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DefenderApplication : Application() {
    private val database by lazy { WorkflowDatabase.open(this, "phone-demo.db") }
    private val workflowStore by lazy { RoomWorkflowStore(database) }
    val demo by lazy { PhoneDemoSession(workflowStore) }
    val findings by lazy { dev.phonedefender.app.investigation.FindingWorkflow(workflowStore) }
    val radioHistory by lazy { dev.phonedefender.storage.RoomRadioHistory(database) }
    override fun onCreate() {
        super.onCreate()
        dev.phonedefender.app.findings.RadioFindings.attach(this)
    }
}

data class PhoneUiState(
    val loading: Boolean = true,
    val running: Boolean = false,
    val records: List<PhoneTestRecord> = emptyList(),
    val selectedId: String? = null,
    val error: String? = null
)

class PhoneDemoViewModel(application: Application) : AndroidViewModel(application) {
    private val session = (application as DefenderApplication).demo
    private val mutable = MutableStateFlow(PhoneUiState())
    val state = mutable.asStateFlow()

    init { refresh() }

    fun refresh() {
        if (mutable.value.running) return
        mutable.update { it.copy(loading = true, error = null) }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val history = session.history()
                mutable.update { it.copy(records = history, loading = false) }
            }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                mutable.update { it.copy(loading = false, error = "Saved tests could not be opened. Retry to check again; your history has not been cleared.") }
            }
        }
    }

    fun run(scenario: PhoneScenario) {
        if (mutable.value.running || mutable.value.loading) return
        mutable.update { it.copy(running = true, error = null, selectedId = null) }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val record = session.run(scenario)
                val history = session.history()
                mutable.update { it.copy(running = false, records = history, selectedId = record.incident.context.incidentId) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                mutable.update { it.copy(running = false, error = "The test could not finish. No live phone traffic was changed. Retry to reload the saved session.") }
            }
        }
    }

    fun open(id: String) { mutable.update { it.copy(selectedId = id) } }
    fun close() { mutable.update { it.copy(selectedId = null) } }
}
