/**
 * CRITICAL FIX: Wallet Payment Integration with Real-time Balance Updates
 * This file handles Razorpay payment success and immediately updates wallet balance
 */

class WalletPaymentIntegration {
    constructor() {
        this.razorpayOptions = null;
        this.currentBalance = 0;
        this.isProcessing = false;
    }

    /**
     * Initialize wallet top-up with Razorpay
     */
    async initiateWalletTopUp(amount, userDetails = {}) {
        if (this.isProcessing) {
            console.warn('Payment already in progress');
            return;
        }

        try {
            this.isProcessing = true;
            this.showLoadingState('Initiating payment...');

            // Create wallet top-up request
            const topUpRequest = {
                amount: parseFloat(amount),
                customerEmail: userDetails.email,
                customerName: userDetails.name,
                customerPhone: userDetails.phone,
                paymentMethod: 'RAZORPAY',
                currency: 'INR'
            };

            // Call backend to initiate top-up
            const response = await fetch('/api/wallet/top-up', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                },
                body: JSON.stringify(topUpRequest)
            });

            const result = await response.json();

            if (result.success && result.gatewayData) {
                this.setupRazorpayPayment(result);
            } else {
                throw new Error(result.message || 'Failed to initiate payment');
            }

        } catch (error) {
            console.error('Error initiating wallet top-up:', error);
            this.showError('Failed to initiate payment: ' + error.message);
            this.isProcessing = false;
        }
    }

    /**
     * Setup Razorpay payment options and open checkout
     */
    setupRazorpayPayment(paymentData) {
        const self = this;
        
        this.razorpayOptions = {
            key: paymentData.razorpayKey,
            amount: paymentData.gatewayData.amount,
            currency: paymentData.gatewayData.currency,
            name: paymentData.gatewayData.name || 'Toll Plaza System',
            description: paymentData.gatewayData.description || 'Wallet Top-up',
            order_id: paymentData.gatewayData.order_id,
            prefill: paymentData.gatewayData.prefill,
            theme: paymentData.gatewayData.theme,
            
            // CRITICAL FIX: Payment success handler
            handler: function(response) {
                console.log('Razorpay payment successful:', response);
                self.handlePaymentSuccess(response);
            },
            
            // Payment failure handler
            modal: {
                ondismiss: function() {
                    console.log('Payment cancelled by user');
                    self.handlePaymentCancel();
                }
            }
        };

        // Open Razorpay checkout
        const rzp = new Razorpay(this.razorpayOptions);
        rzp.on('payment.failed', (response) => {
            console.error('Razorpay payment failed:', response);
            this.handlePaymentFailure(response);
        });

        this.hideLoadingState();
        rzp.open();
    }

    /**
     * CRITICAL FIX: Handle successful payment and update wallet balance
     */
    async handlePaymentSuccess(razorpayResponse) {
        try {
            this.showLoadingState('Processing payment...');
            
            console.log('Processing payment success:', razorpayResponse);

            // Call backend to verify payment and update wallet
            const verificationResponse = await fetch('/api/wallet/razorpay/callback', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                },
                body: JSON.stringify({
                    razorpay_order_id: razorpayResponse.razorpay_order_id,
                    razorpay_payment_id: razorpayResponse.razorpay_payment_id,
                    razorpay_signature: razorpayResponse.razorpay_signature
                })
            });

            const result = await verificationResponse.json();

            if (result.success) {
                // CRITICAL FIX: Immediately update UI with new balance
                await this.refreshWalletBalance();
                
                this.showSuccess(`Payment successful! ₹${result.amount} added to your wallet.`);
                
                // Trigger wallet balance update event for other components
                this.triggerWalletUpdateEvent(result);
                
                console.log('Wallet balance updated successfully:', result);
                
            } else {
                throw new Error(result.message || 'Payment verification failed');
            }

        } catch (error) {
            console.error('Error processing payment success:', error);
            this.showError('Payment successful but wallet update failed. Please contact support.');
        } finally {
            this.isProcessing = false;
            this.hideLoadingState();
        }
    }

    /**
     * Handle payment failure
     */
    handlePaymentFailure(response) {
        console.error('Payment failed:', response);
        this.showError('Payment failed: ' + (response.error.description || 'Unknown error'));
        this.isProcessing = false;
        this.hideLoadingState();
    }

    /**
     * Handle payment cancellation
     */
    handlePaymentCancel() {
        console.log('Payment cancelled by user');
        this.showError('Payment cancelled');
        this.isProcessing = false;
        this.hideLoadingState();
    }

    /**
     * CRITICAL FIX: Refresh wallet balance from server
     */
    async refreshWalletBalance() {
        try {
            const response = await fetch('/api/wallet/balance', {
                method: 'GET',
                headers: {
                    'Authorization': `Bearer ${this.getAuthToken()}`
                }
            });

            const result = await response.json();

            if (result.success) {
                this.currentBalance = result.balance;
                this.updateBalanceDisplay(result.balance);
                return result.balance;
            } else {
                throw new Error('Failed to fetch wallet balance');
            }

        } catch (error) {
            console.error('Error refreshing wallet balance:', error);
            return null;
        }
    }

    /**
     * Update balance display in UI
     */
    updateBalanceDisplay(balance) {
        // Update all wallet balance elements on the page
        const balanceElements = document.querySelectorAll(
            '.wallet-balance, [data-wallet-balance], #walletBalance, .current-balance'
        );
        
        balanceElements.forEach(element => {
            if (element.tagName === 'INPUT') {
                element.value = `₹${balance.toFixed(2)}`;
            } else {
                element.textContent = `₹${balance.toFixed(2)}`;
            }
        });

        // Update balance in any data attributes
        document.querySelectorAll('[data-balance]').forEach(element => {
            element.setAttribute('data-balance', balance);
        });
    }

    /**
     * Trigger custom event for wallet balance update
     */
    triggerWalletUpdateEvent(paymentResult) {
        const event = new CustomEvent('walletBalanceUpdated', {
            detail: {
                newBalance: paymentResult.balanceAfter || paymentResult.currentBalance,
                previousBalance: paymentResult.balanceBefore,
                amount: paymentResult.amount,
                transactionId: paymentResult.transactionId,
                paymentId: paymentResult.gatewayPaymentId
            }
        });
        
        document.dispatchEvent(event);
        window.dispatchEvent(event);
    }

    /**
     * Get authentication token
     */
    getAuthToken() {
        // Try multiple ways to get the auth token
        const token = localStorage.getItem('authToken') || 
                     sessionStorage.getItem('authToken') ||
                     document.querySelector('meta[name="_csrf_token"]')?.getAttribute('content') ||
                     '';
        return token;
    }

    /**
     * Show loading state
     */
    showLoadingState(message = 'Processing...') {
        // Create or update loading overlay
        let overlay = document.getElementById('wallet-payment-loading');
        if (!overlay) {
            overlay = document.createElement('div');
            overlay.id = 'wallet-payment-loading';
            overlay.style.cssText = `
                position: fixed;
                top: 0;
                left: 0;
                width: 100%;
                height: 100%;
                background: rgba(0,0,0,0.5);
                display: flex;
                justify-content: center;
                align-items: center;
                z-index: 9999;
                color: white;
                font-size: 18px;
            `;
            document.body.appendChild(overlay);
        }
        overlay.innerHTML = `<div>${message}</div>`;
        overlay.style.display = 'flex';
    }

    /**
     * Hide loading state
     */
    hideLoadingState() {
        const overlay = document.getElementById('wallet-payment-loading');
        if (overlay) {
            overlay.style.display = 'none';
        }
    }

    /**
     * Show success message
     */
    showSuccess(message) {
        this.showNotification(message, 'success');
    }

    /**
     * Show error message
     */
    showError(message) {
        this.showNotification(message, 'error');
    }

    /**
     * Show notification
     */
    showNotification(message, type = 'info') {
        // Create notification element
        const notification = document.createElement('div');
        notification.style.cssText = `
            position: fixed;
            top: 20px;
            right: 20px;
            padding: 15px 20px;
            border-radius: 5px;
            color: white;
            font-weight: bold;
            z-index: 10000;
            max-width: 400px;
            box-shadow: 0 4px 8px rgba(0,0,0,0.2);
        `;

        // Set background color based on type
        switch (type) {
            case 'success':
                notification.style.backgroundColor = '#4CAF50';
                break;
            case 'error':
                notification.style.backgroundColor = '#f44336';
                break;
            default:
                notification.style.backgroundColor = '#2196F3';
        }

        notification.textContent = message;
        document.body.appendChild(notification);

        // Remove notification after 5 seconds
        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 5000);
    }
}

// Create global instance
window.walletPaymentIntegration = new WalletPaymentIntegration();

// Auto-refresh wallet balance on page load
document.addEventListener('DOMContentLoaded', () => {
    if (window.walletPaymentIntegration) {
        window.walletPaymentIntegration.refreshWalletBalance();
    }
});

// Listen for wallet update events and refresh other components
document.addEventListener('walletBalanceUpdated', (event) => {
    console.log('Wallet balance updated event received:', event.detail);
    
    // Refresh any wallet-dependent components
    if (typeof refreshDashboardStats === 'function') {
        refreshDashboardStats();
    }
    
    // Update transaction history if visible
    if (typeof refreshTransactionHistory === 'function') {
        refreshTransactionHistory();
    }
});

// Export for use in other scripts
if (typeof module !== 'undefined' && module.exports) {
    module.exports = WalletPaymentIntegration;
}