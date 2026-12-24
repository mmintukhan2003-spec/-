package com.example.payment

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.RechargePackage
import com.example.data.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.razorpay.Checkout
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject

sealed interface RazorpayOutcome {
    data class Success(val pkg: RechargePackage, val paymentId: String) : RazorpayOutcome
    data class Failure(val code: Int, val message: String) : RazorpayOutcome
}

/**
 * Bridge between Compose UI, MainActivity (PaymentResultWithDataListener), and Razorpay Standard Checkout SDK.
 * Reads ONLY the public RAZORPAY_KEY_ID from BuildConfig (via AI Studio Secrets panel).
 * Never stores or accesses the Razorpay Key Secret on the client device.
 */
object RazorpayPaymentBridge {
    private const val TAG = "RazorpayPayment"
    private const val PLACEHOLDER_KEY = "RAZORPAY_KEY_ID_PLACEHOLDER"

    private var pendingPackage: RechargePackage? = null

    private val _outcomes = MutableSharedFlow<RazorpayOutcome>(extraBufferCapacity = 4)
    val outcomes: SharedFlow<RazorpayOutcome> = _outcomes.asSharedFlow()

    fun isConfigured(): Boolean {
        val key = BuildConfig.RAZORPAY_KEY_ID.trim()
        return key.isNotBlank() &&
            key != PLACEHOLDER_KEY &&
            (key.startsWith("rzp_test_") || key.startsWith("rzp_live_"))
    }

    fun isTestMode(): Boolean = BuildConfig.RAZORPAY_KEY_ID.trim().startsWith("rzp_test_")

    fun preload(context: Context) {
        if (!isConfigured()) return
        try {
            Checkout.preload(context.applicationContext)
        } catch (e: Exception) {
            Log.w(TAG, "Razorpay preload skipped: ${e.message}")
        }
    }

    fun startCheckout(
        activity: Activity,
        pkg: RechargePackage,
        user: UserAccount?,
        merchantName: String
    ): Result<Unit> {
        if (!isConfigured()) {
            return Result.failure(
                IllegalStateException("RAZORPAY_KEY_ID is not configured in AI Studio Secrets.")
            )
        }
        val keyId = BuildConfig.RAZORPAY_KEY_ID.trim()
        val authUser = Firebase.auth.currentUser
        return try {
            pendingPackage = pkg
            val checkout = Checkout()
            checkout.setKeyID(keyId)

            val options = JSONObject().apply {
                put("name", merchantName.ifBlank { "RUMIVO Official" })
                put("description", "RUMIVO ${pkg.label} Coin Recharge")
                put("currency", "INR")
                put("amount", pkg.inrAmount * 100L) // paise
                put("theme", JSONObject().apply {
                    put("color", "#0A1638")
                })
                put("prefill", JSONObject().apply {
                    val email = authUser?.email.orEmpty()
                    val phone = authUser?.phoneNumber.orEmpty()
                    if (email.isNotBlank()) put("email", email)
                    if (phone.isNotBlank()) put("contact", phone)
                })
                put("notes", JSONObject().apply {
                    put("digital_id", user?.digitalId ?: "")
                    put("package_id", pkg.id)
                    put("coins", pkg.coins.toString())
                })
            }
            checkout.open(activity, options)
            Result.success(Unit)
        } catch (e: Exception) {
            pendingPackage = null
            Log.e(TAG, "Failed to open Razorpay Checkout", e)
            Result.failure(e)
        }
    }

    fun onPaymentSuccess(paymentId: String?) {
        val pkg = pendingPackage
        pendingPackage = null
        if (pkg != null) {
            val cleanId = paymentId?.trim().orEmpty().ifBlank { "rzp_verified" }
            _outcomes.tryEmit(RazorpayOutcome.Success(pkg, cleanId))
        }
    }

    fun onPaymentError(code: Int, response: String?) {
        pendingPackage = null
        val readable = response?.take(120)?.ifBlank { "Payment cancelled" } ?: "Payment cancelled"
        _outcomes.tryEmit(RazorpayOutcome.Failure(code, readable))
    }
}
