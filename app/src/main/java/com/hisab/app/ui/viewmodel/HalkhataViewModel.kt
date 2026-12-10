package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.HalkhataEvent
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.data.repository.HalkhataReport
import com.hisab.app.data.repository.HalkhataRepository
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.HalkhataCardDesign
import com.hisab.app.util.HalkhataCardHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HalkhataInviteGroup(val bengaliLabel: String) {
    ALL("সবাই"),
    BAKI_ONLY("শুধু যাদের বাকি আছে"),
    BY_VILLAGE("গ্রাম অনুযায়ী")
}

data class HalkhataUiState(
    val eventDateMillis: Long = BengaliFormat.defaultPohelaBoishakhMillis(),
    val discountPercent: Double = 5.0,
    val carryForwardDefault: Boolean = true,
    val note: String = "",
    val inviteGroup: HalkhataInviteGroup = HalkhataInviteGroup.BAKI_ONLY,
    val selectedVillage: String? = null,
    val villages: List<String> = emptyList(),
    val allCustomers: List<CustomerSummary> = emptyList(),
    val invitedCustomers: List<CustomerSummary> = emptyList(),
    val settings: Settings = Settings(),
    val invitationTemplate: String = Settings.DEFAULT_HALKHATA_TEMPLATE,
    val selectedDesign: HalkhataCardDesign = HalkhataCardDesign.TEMPLATE_3,
    val cardInvitationText: String = HalkhataCardHelper.SUGGESTED_INVITATION_TEXTS.first(),
    val report: HalkhataReport = HalkhataReport(0.0, 0.0, 0.0, 0.0),
    val savedEvents: List<HalkhataEvent> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class HalkhataViewModel(
    private val halkhataRepository: HalkhataRepository,
    customerRepository: CustomerRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val eventDateMillis = MutableStateFlow(BengaliFormat.defaultPohelaBoishakhMillis())
    private val discountPercent = MutableStateFlow(5.0)
    private val carryForwardDefault = MutableStateFlow(true)
    private val note = MutableStateFlow("")
    private val inviteGroup = MutableStateFlow(HalkhataInviteGroup.BAKI_ONLY)
    private val selectedVillage = MutableStateFlow<String?>(null)
    private val selectedDesign = MutableStateFlow(HalkhataCardDesign.TEMPLATE_3)
    private val cardInvitationText = MutableStateFlow(HalkhataCardHelper.SUGGESTED_INVITATION_TEXTS.first())
    private val customTemplateOverride = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val latest = halkhataRepository.observeLatestEvent().firstOrNull()
            if (latest != null) {
                eventDateMillis.value = latest.date
                discountPercent.value = latest.discountPercent
                carryForwardDefault.value = latest.carryForward
                note.value = latest.note
            }
        }
    }

    private val reportFlow = eventDateMillis.flatMapLatest { dateMillis ->
        val (start, end) = BengaliFormat.dayRange(dateMillis)
        halkhataRepository.observeDayReport(start, end)
    }

    private data class HalkhataConfig(
        val eventDateMillis: Long,
        val discountPercent: Double,
        val carryForward: Boolean,
        val note: String,
        val inviteGroup: HalkhataInviteGroup
    )

    private data class CardConfig(
        val selectedVillage: String?,
        val selectedDesign: HalkhataCardDesign,
        val cardInvitationText: String,
        val customTemplateOverride: String?
    )

    private val configFlow = combine(
        eventDateMillis,
        discountPercent,
        carryForwardDefault,
        note,
        inviteGroup
    ) { date, disc, carry, n, group ->
        HalkhataConfig(date, disc, carry, n, group)
    }

    private val cardConfigFlow = combine(
        selectedVillage,
        selectedDesign,
        cardInvitationText,
        customTemplateOverride
    ) { village, design, cardText, tmplOverride ->
        CardConfig(village, design, cardText, tmplOverride)
    }

    val uiState: StateFlow<HalkhataUiState> = combine(
        configFlow,
        cardConfigFlow,
        customerRepository.observeCustomerSummaries(),
        settingsRepository.observeSettings(),
        reportFlow.combine(halkhataRepository.observeAllEvents()) { report, events -> report to events }
    ) { config, card, customers, settings, reportAndEvents ->
        val (report, events) = reportAndEvents
        val villages = customers.map { it.customer.village.ifBlank { "অন্যান্য" } }.distinct().sorted()
        val effectiveVillage = card.selectedVillage ?: villages.firstOrNull()
        val invited = when (config.inviteGroup) {
            HalkhataInviteGroup.ALL -> customers
            HalkhataInviteGroup.BAKI_ONLY -> customers.filter { it.totalBaki > 0.005 }
            HalkhataInviteGroup.BY_VILLAGE -> customers.filter {
                it.customer.village.ifBlank { "অন্যান্য" } == effectiveVillage
            }
        }

        HalkhataUiState(
            eventDateMillis = config.eventDateMillis,
            discountPercent = config.discountPercent,
            carryForwardDefault = config.carryForward,
            note = config.note,
            inviteGroup = config.inviteGroup,
            selectedVillage = effectiveVillage,
            villages = villages,
            allCustomers = customers,
            invitedCustomers = invited,
            settings = settings,
            invitationTemplate = card.customTemplateOverride ?: settings.halkhataTemplate,
            selectedDesign = card.selectedDesign,
            cardInvitationText = card.cardInvitationText,
            report = report,
            savedEvents = events
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HalkhataUiState())

    fun setEventDate(millis: Long) { eventDateMillis.value = millis }
    fun setDiscountPercent(percent: Double) { discountPercent.value = percent.coerceIn(0.0, 100.0) }
    fun setCarryForward(carry: Boolean) { carryForwardDefault.value = carry }
    fun setNote(value: String) { note.value = value }
    fun setInviteGroup(group: HalkhataInviteGroup) { inviteGroup.value = group }
    fun setSelectedVillage(village: String) { selectedVillage.value = village }
    fun setSelectedDesign(design: HalkhataCardDesign) { selectedDesign.value = design }
    fun setCardInvitationText(text: String) { cardInvitationText.value = text }
    fun setInvitationTemplate(template: String) { customTemplateOverride.value = template }

    fun saveEventAndTemplate(onSaved: () -> Unit) {
        viewModelScope.launch {
            val current = uiState.value
            halkhataRepository.saveEvent(
                HalkhataEvent(
                    date = current.eventDateMillis,
                    discountPercent = current.discountPercent,
                    carryForward = current.carryForwardDefault,
                    note = current.note.trim()
                )
            )
            if (current.invitationTemplate != current.settings.halkhataTemplate) {
                settingsRepository.saveSettings(
                    current.settings.copy(halkhataTemplate = current.invitationTemplate)
                )
            }
            onSaved()
        }
    }

    fun settleCustomerWithDiscount(customer: CustomerSummary, paymentMethod: PaymentMethod = PaymentMethod.CASH) {
        viewModelScope.launch {
            val state = uiState.value
            halkhataRepository.settleWithDiscount(
                customerId = customer.customer.id,
                eventDate = state.eventDateMillis,
                currentBalance = customer.totalBaki,
                discountPercent = state.discountPercent,
                paymentMethod = paymentMethod
            )
        }
    }

    fun waiveCustomerBaki(customer: CustomerSummary) {
        viewModelScope.launch {
            halkhataRepository.waiveRemainingBaki(
                customerId = customer.customer.id,
                eventDate = uiState.value.eventDateMillis,
                currentBalance = customer.totalBaki
            )
        }
    }
}
