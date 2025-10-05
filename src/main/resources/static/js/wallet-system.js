/**
 * Comprehensive Wallet System Frontend
 * Handles wallet balance display, top-up, payments, and transaction history
 */

class WalletSystem {
    constructor() {
        this.apiBase = '/api/wallet';
        this.currentBalance = 0;
        this.isTopUpInProgress = false;
        this.refreshInterval = null;
        this.init();
    }

    init() {
        this.loadWalletBalance();
        this.setupEventListeners();
        this.startAutoRefresh();
    }

    // ===============================
    // WALLET BALANCE MANAGEMENT
    // ===============================

    async loadWalletBalance() {
        try {
            const response = await fetch(`${this.apiBase}/balance`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                }
            });

            if (response.ok) {
                const data = await response.json();
                this.currentBalance = data.balance || 0;
                this.updateBalanceDisplay(data);
                this.checkLowBalance();
            } else {
                console.error('Failed to load wallet balance');
                this.showError('Failed to load wallet balance');
            }
        } catch (error) {
            console.error('Error loading wallet balance:', error);
            this.showError('Network error while loading balance');
        }
    }

    updateBalanceDisplay(data) {
        // Update main balance display
        const balanceElements = document.querySelectorAll('.wallet-balance');
        balanceElements.forEach(element => {
            element.textContent = this.formatCurrency(data.balance || 0);
        });

        // Update formatted balance display
        const formattedElements = document.querySelectorAll('.wallet-balance-formatted');
        formattedElements.forEach(element => {
            element.textContent = data.formattedBalance || this.formatCurrency(data.balance || 0);
        });

        // Update balance card if exists
        const balanceCard = document.getElementById('wallet-balance-card');
        if (balanceCard) {
            balanceCard.innerHTML = `
                <div class="card border-primary">
                    <div class="card-body text-center">
                        <h5 class="card-title text-primary">
                            <i class="fas fa-wallet"></i> Wallet Balance
                        </h5>
                        <h2 class="text-success mb-3">${this.formatCurrency(data.balance || 0)}</h2>
                        <div class="row text-center">
                            <div class="col-6">
                                <button class="btn btn-primary btn-sm" onclick="walletSystem.showTopUpModal()">
                                    <i class="fas fa-plus"></i> Top Up
                                </button>
                            </div>
                            <div class="col-6">
                                <button class="btn btn-outline-secondary btn-sm" onclick="walletSystem.showTransactionHistory()">
                                    <i class="fas fa-history"></i> History
                                </button>
                            </div>
                        </div>
                    </div>
                </div>
            `;
        }

        // Update navbar wallet display
        const navWalletElement = document.getElementById('nav-wallet-balance');
        if (navWalletElement) {
            navWalletElement.innerHTML = `
                <i class="fas fa-wallet"></i> ${this.formatCurrency(data.balance || 0)}
            `;
        }
    }

    // ===============================
    // WALLET TOP-UP FUNCTIONALITY
    // ===============================

    showTopUpModal() {
        const modal = document.getElementById('topUpModal') || this.createTopUpModal();
        const bootstrapModal = new bootstrap.Modal(modal);
        bootstrapModal.show();
    }

    createTopUpModal() {
        const modal = document.createElement('div');
        modal.className = 'modal fade';
        modal.id = 'topUpModal';
        modal.innerHTML = `
            <div class="modal-dialog">
                <div class="modal-content">
                    <div class="modal-header">
                        <h5 class="modal-title">
                            <i class="fas fa-plus-circle"></i> Top Up Wallet
                        </h5>
                        <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                    </div>
                    <div class="modal-body">
                        <form id="topUpForm">
                            <div class="mb-3">
                                <label class="form-label">Amount (₹)</label>
                                <div class="input-group">
                                    <span class="input-group-text">₹</span>
                                    <input type="number" class="form-control" id="topUpAmount" 
                                           min="10" max="10000" step="0.01" required>
                                </div>
                                <div class="form-text">Minimum: ₹10, Maximum: ₹10,000</div>
                            </div>
                            
                            <div class="mb-3">
                                <label class="form-label">Quick Amounts</label>
                                <div class="d-flex gap-2 flex-wrap">
                                    <button type="button" class="btn btn-outline-primary btn-sm" onclick="walletSystem.setTopUpAmount(10)">₹10</button>
                                    <button type="button" class="btn btn-outline-primary btn-sm" onclick="walletSystem.setTopUpAmount(100)">₹100</button>
                                    <button type="button" class="btn btn-outline-primary btn-sm" onclick="walletSystem.setTopUpAmount(500)">₹500</button>
                                    <button type="button" class="btn btn-outline-primary btn-sm" onclick="walletSystem.setTopUpAmount(1000)">₹1,000</button>
                                    <button type="button" class="btn btn-outline-primary btn-sm" onclick="walletSystem.setTopUpAmount(2000)">₹2,000</button>
                                </div>
                            </div>

                            <div class="mb-3">
                                <label class="form-label">Payment Method</label>
                                <div class="form-check">
                                    <input class="form-check-input" type="radio" name="paymentMethod" 
                                           id="razorpay" value="razorpay" checked>
                                    <label class="form-check-label" for="razorpay">
                                        <i class="fab fa-cc-visa"></i> Razorpay (Cards, UPI, Netbanking)
                                    </label>
                                </div>
                            </div>

                            <div class="alert alert-info">
                                <i class="fas fa-info-circle"></i>
                                Your current balance: <strong>${this.formatCurrency(this.currentBalance)}</strong>
                            </div>
                        </form>
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancel</button>
                        <button type="button" class="btn btn-primary" onclick="walletSystem.initiateTopUp()" 
                                id="topUpButton">
                            <i class="fas fa-credit-card"></i> Pay Now
                        </button>
                    </div>
                </div>
            </div>
        `;
        
        document.body.appendChild(modal);
        return modal;
    }

    setTopUpAmount(amount) {
        document.getElementById('topUpAmount').value = amount;
    }

    async initiateTopUp() {
        if (this.isTopUpInProgress) return;

        const amount = parseFloat(document.getElementById('topUpAmount').value);
        const paymentMethod = document.querySelector('input[name="paymentMethod"]:checked').value;

        if (!amount || amount < 10 || amount > 10000) {
            this.showError('Please enter a valid amount between ₹10 and ₹10,000');
            return;
        }

        this.isTopUpInProgress = true;
        this.setButtonLoading('topUpButton', true);

        try {
            const response = await fetch(`${this.apiBase}/top-up`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                },
                body: JSON.stringify({
                    amount: amount,
                    paymentMethod: paymentMethod,
                    customerName: this.getCurrentUserName(),
                    customerEmail: this.getCurrentUserEmail()
                })
            });

            const data = await response.json();

            if (response.ok && data.success) {
                if (paymentMethod === 'razorpay') {
                    this.processRazorpayPayment(data);
                } else {
                    this.showError('Payment method not supported yet');
                }
            } else {
                this.showError(data.message || 'Failed to initiate top-up');
            }
        } catch (error) {
            console.error('Error initiating top-up:', error);
            this.showError('Network error during top-up initiation');
        } finally {
            this.isTopUpInProgress = false;
            this.setButtonLoading('topUpButton', false);
        }
    }

    processRazorpayPayment(paymentData) {
        const options = {
            key: paymentData.razorpayKey,
            amount: paymentData.gatewayData.amount,
            currency: paymentData.gatewayData.currency,
            name: paymentData.gatewayData.name,
            description: paymentData.gatewayData.description,
            order_id: paymentData.razorpayOrderId,
            prefill: paymentData.gatewayData.prefill,
            theme: paymentData.gatewayData.theme,
            handler: (response) => {
                this.verifyRazorpayPayment(response);
            },
            modal: {
                ondismiss: () => {
                    this.showError('Payment was cancelled');
                }
            }
        };

        const razorpayInstance = new Razorpay(options);
        razorpayInstance.open();

        // Close the top-up modal
        const modal = bootstrap.Modal.getInstance(document.getElementById('topUpModal'));
        if (modal) modal.hide();
    }

    async verifyRazorpayPayment(response) {
        try {
            console.log('🔍 Verifying Razorpay payment:', response);
            
            const verificationResponse = await fetch(`${this.apiBase}/verify-top-up`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                },
                body: JSON.stringify({
                    razorpay_order_id: response.razorpay_order_id,
                    razorpay_payment_id: response.razorpay_payment_id,
                    razorpay_signature: response.razorpay_signature
                })
            });

            const data = await verificationResponse.json();
            console.log('💳 Verification response:', data);

            if (verificationResponse.ok && data.success) {
                this.showSuccess(`Wallet top-up successful! Added ${this.formatCurrency(data.amount)} to your wallet.`);
                this.loadWalletBalance(); // Refresh balance
                this.loadTransactionHistory(); // Refresh transaction history
                
                // Dispatch event for dashboard to refresh
                document.dispatchEvent(new CustomEvent('paymentSuccess', {
                    detail: { amount: data.amount, balance: data.currentBalance }
                }));
            } else {
                console.error('❌ Payment verification failed:', data);
                this.showError(data.message || 'Payment verification failed');
                
                // If verification fails, try the fallback callback endpoint
                console.log('🔄 Trying fallback callback endpoint...');
                await this.fallbackRazorpayCallback(response);
            }
        } catch (error) {
            console.error('❌ Error verifying payment:', error);
            this.showError('Payment verification failed');
            
            // Try fallback callback as last resort
            await this.fallbackRazorpayCallback(response);
        }
    }
    
    /**
     * Fallback method to handle Razorpay callback when primary verification fails
     */
    async fallbackRazorpayCallback(response) {
        try {
            console.log('🔄 Attempting fallback callback...');
            
            const callbackResponse = await fetch(`${this.apiBase}/razorpay/callback`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                },
                body: JSON.stringify({
                    razorpay_order_id: response.razorpay_order_id,
                    razorpay_payment_id: response.razorpay_payment_id,
                    razorpay_signature: response.razorpay_signature
                })
            });
            
            const callbackData = await callbackResponse.json();
            console.log('🔄 Callback response:', callbackData);
            
            if (callbackResponse.ok && callbackData.success) {
                this.showSuccess(`Payment processed! Added ${this.formatCurrency(callbackData.amount)} to your wallet.`);
                this.loadWalletBalance();
                this.loadTransactionHistory();
                
                document.dispatchEvent(new CustomEvent('paymentSuccess', {
                    detail: { amount: callbackData.amount, balance: callbackData.currentBalance }
                }));
            } else {
                console.error('❌ Fallback callback also failed:', callbackData);
                this.showError('Payment processing failed. Please contact support if money was deducted.');
            }
        } catch (error) {
            console.error('❌ Fallback callback error:', error);
            this.showError('Payment processing failed. Please contact support if money was deducted.');
        }
    }

    // ===============================
    // DUAL PAYMENT SYSTEM (CRITICAL FEATURE)
    // ===============================

    createPaymentOptionsModal(amount, tollPlazaId, vehicleId, description) {
        const modal = document.createElement('div');
        modal.className = 'modal fade';
        modal.id = 'paymentOptionsModal';
        modal.innerHTML = `
            <div class="modal-dialog">
                <div class="modal-content">
                    <div class="modal-header">
                        <h5 class="modal-title">
                            <i class="fas fa-credit-card"></i> Choose Payment Method
                        </h5>
                        <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                    </div>
                    <div class="modal-body">
                        <div class="payment-summary mb-4">
                            <h6>Payment Summary</h6>
                            <div class="d-flex justify-content-between">
                                <span>Amount:</span>
                                <strong>${this.formatCurrency(amount)}</strong>
                            </div>
                            <div class="d-flex justify-content-between">
                                <span>Current Wallet Balance:</span>
                                <strong>${this.formatCurrency(this.currentBalance)}</strong>
                            </div>
                        </div>

                        <div class="payment-methods">
                            <div class="form-check payment-option mb-3">
                                <input class="form-check-input" type="radio" name="paymentOption" 
                                       id="walletPayment" value="wallet" 
                                       ${this.currentBalance >= amount ? 'checked' : 'disabled'}>
                                <label class="form-check-label" for="walletPayment">
                                    <div class="d-flex justify-content-between align-items-center">
                                        <div>
                                            <i class="fas fa-wallet text-success"></i>
                                            <strong>Pay via Wallet Balance</strong>
                                            <br>
                                            <small class="text-muted">Instant payment from your wallet</small>
                                        </div>
                                        <div class="text-end">
                                            ${this.currentBalance >= amount ? 
                                                '<span class="badge bg-success">Available</span>' : 
                                                '<span class="badge bg-danger">Insufficient</span>'
                                            }
                                        </div>
                                    </div>
                                </label>
                            </div>

                            <div class="form-check payment-option mb-3">
                                <input class="form-check-input" type="radio" name="paymentOption" 
                                       id="razorpayPayment" value="razorpay" 
                                       ${this.currentBalance < amount ? 'checked' : ''}>
                                <label class="form-check-label" for="razorpayPayment">
                                    <div>
                                        <i class="fab fa-cc-visa text-primary"></i>
                                        <strong>Pay via Razorpay</strong>
                                        <br>
                                        <small class="text-muted">Cards, UPI, Netbanking, Wallets</small>
                                    </div>
                                </label>
                            </div>
                        </div>

                        ${this.currentBalance < amount ? `
                            <div class="alert alert-warning">
                                <i class="fas fa-exclamation-triangle"></i>
                                <strong>Insufficient wallet balance!</strong><br>
                                You need ${this.formatCurrency(amount - this.currentBalance)} more to pay via wallet.
                                <a href="#" onclick="walletSystem.showTopUpModal()" class="alert-link">Top up now</a>
                            </div>
                        ` : ''}
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancel</button>
                        <button type="button" class="btn btn-primary" onclick="walletSystem.processSelectedPayment(${amount}, ${tollPlazaId}, ${vehicleId}, '${description}')" 
                                id="processPaymentButton">
                            <i class="fas fa-arrow-right"></i> Proceed to Pay
                        </button>
                    </div>
                </div>
            </div>
        `;
        
        // Remove existing modal if present
        const existingModal = document.getElementById('paymentOptionsModal');
        if (existingModal) {
            existingModal.remove();
        }
        
        document.body.appendChild(modal);
        const bootstrapModal = new bootstrap.Modal(modal);
        bootstrapModal.show();
    }

    async processSelectedPayment(amount, tollPlazaId, vehicleId, description) {
        const selectedPayment = document.querySelector('input[name="paymentOption"]:checked');
        if (!selectedPayment) {
            this.showError('Please select a payment method');
            return;
        }

        const paymentMethod = selectedPayment.value;
        this.setButtonLoading('processPaymentButton', true);

        try {
            if (paymentMethod === 'wallet') {
                await this.processWalletPayment(amount, tollPlazaId, vehicleId, description);
            } else if (paymentMethod === 'razorpay') {
                await this.processRazorpayTollPayment(amount, tollPlazaId, vehicleId, description);
            }
        } finally {
            this.setButtonLoading('processPaymentButton', false);
        }
    }

    async processWalletPayment(amount, tollPlazaId, vehicleId, description) {
        try {
            const response = await fetch(`${this.apiBase}/pay-new`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                },
                body: JSON.stringify({
                    amount: amount,
                    description: description,
                    tollPlazaId: tollPlazaId,
                    vehicleId: vehicleId
                })
            });

            const data = await response.json();

            if (response.ok && data.success) {
                // Close payment options modal
                const modal = bootstrap.Modal.getInstance(document.getElementById('paymentOptionsModal'));
                if (modal) modal.hide();

                this.showSuccess(`Payment successful! Paid ${this.formatCurrency(amount)} from your wallet.`);
                this.loadWalletBalance(); // Refresh balance
                this.loadTransactionHistory(); // Refresh transaction history
                
                // Redirect to success page or update UI
                setTimeout(() => {
                    window.location.reload();
                }, 2000);
            } else {
                this.showError(data.message || 'Wallet payment failed');
            }
        } catch (error) {
            console.error('Error processing wallet payment:', error);
            this.showError('Network error during wallet payment');
        }
    }

    // ===============================
    // TRANSACTION HISTORY
    // ===============================

    async loadTransactionHistory(page = 0, size = 10) {
        try {
            const response = await fetch(`${this.apiBase}/transactions?page=${page}&size=${size}`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                }
            });

            if (response.ok) {
                const data = await response.json();
                this.displayTransactionHistory(data);
            } else {
                console.error('Failed to load transaction history');
            }
        } catch (error) {
            console.error('Error loading transaction history:', error);
        }
    }

    displayTransactionHistory(data) {
        const container = document.getElementById('transactionHistoryContainer');
        if (!container) return;

        if (!data.transactions || data.transactions.length === 0) {
            container.innerHTML = `
                <div class="text-center py-4">
                    <i class="fas fa-history fa-3x text-muted mb-3"></i>
                    <p class="text-muted">No transactions yet</p>
                </div>
            `;
            return;
        }

        let html = '<div class="list-group">';
        
        data.transactions.forEach(transaction => {
            const isCredit = ['TOP_UP', 'REFUND', 'ADJUSTMENT'].includes(transaction.transactionType);
            const iconClass = isCredit ? 'fa-plus-circle text-success' : 'fa-minus-circle text-danger';
            const amountClass = isCredit ? 'text-success' : 'text-danger';
            const sign = isCredit ? '+' : '-';

            html += `
                <div class="list-group-item">
                    <div class="d-flex justify-content-between align-items-center">
                        <div class="d-flex align-items-center">
                            <i class="fas ${iconClass} me-3"></i>
                            <div>
                                <h6 class="mb-1">${transaction.description}</h6>
                                <small class="text-muted">${this.formatDateTime(transaction.createdAt)}</small>
                            </div>
                        </div>
                        <div class="text-end">
                            <div class="${amountClass} fw-bold">
                                ${sign}${this.formatCurrency(transaction.amount)}
                            </div>
                            <small class="text-muted">
                                Balance: ${this.formatCurrency(transaction.balanceAfter)}
                            </small>
                        </div>
                    </div>
                </div>
            `;
        });

        html += '</div>';

        // Add pagination if needed
        if (data.totalPages > 1) {
            html += this.createPagination(data.currentPage, data.totalPages);
        }

        container.innerHTML = html;
    }

    showTransactionHistory() {
        this.loadTransactionHistory();
        
        // Create or show transaction history modal
        let modal = document.getElementById('transactionHistoryModal');
        if (!modal) {
            modal = this.createTransactionHistoryModal();
        }
        
        const bootstrapModal = new bootstrap.Modal(modal);
        bootstrapModal.show();
    }

    createTransactionHistoryModal() {
        const modal = document.createElement('div');
        modal.className = 'modal fade';
        modal.id = 'transactionHistoryModal';
        modal.innerHTML = `
            <div class="modal-dialog modal-lg">
                <div class="modal-content">
                    <div class="modal-header">
                        <h5 class="modal-title">
                            <i class="fas fa-history"></i> Transaction History
                        </h5>
                        <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                    </div>
                    <div class="modal-body">
                        <div id="transactionHistoryContainer">
                            <div class="text-center py-4">
                                <div class="spinner-border text-primary" role="status">
                                    <span class="visually-hidden">Loading...</span>
                                </div>
                                <p class="mt-2">Loading transaction history...</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `;
        
        document.body.appendChild(modal);
        return modal;
    }

    // ===============================
    // UTILITY METHODS
    // ===============================

    setupEventListeners() {
        // Listen for wallet balance updates
        document.addEventListener('walletBalanceUpdated', (event) => {
            this.currentBalance = event.detail.balance;
            this.updateBalanceDisplay(event.detail);
        });

        // Listen for successful payments
        document.addEventListener('paymentSuccess', (event) => {
            this.loadWalletBalance();
            this.loadTransactionHistory();
        });
    }

    startAutoRefresh() {
        // Refresh balance every 30 seconds
        this.refreshInterval = setInterval(() => {
            this.loadWalletBalance();
        }, 30000);
    }

    stopAutoRefresh() {
        if (this.refreshInterval) {
            clearInterval(this.refreshInterval);
            this.refreshInterval = null;
        }
    }

    checkLowBalance() {
        const lowBalanceThreshold = 50; // ₹50
        if (this.currentBalance <= lowBalanceThreshold) {
            this.showWarning(`Low wallet balance! Current balance: ${this.formatCurrency(this.currentBalance)}. Consider topping up.`);
        }
    }

    formatCurrency(amount) {
        return '₹' + parseFloat(amount || 0).toFixed(2);
    }

    formatDateTime(dateTimeString) {
        const date = new Date(dateTimeString);
        return date.toLocaleString('en-IN');
    }

    setButtonLoading(buttonId, loading) {
        const button = document.getElementById(buttonId);
        if (!button) return;

        if (loading) {
            button.disabled = true;
            button.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Processing...';
        } else {
            button.disabled = false;
            // Reset to original text (this should be improved to store original text)
            button.innerHTML = button.innerHTML.replace('<i class="fas fa-spinner fa-spin"></i> Processing...', 'Pay Now');
        }
    }

    getAuthToken() {
        // This should be implemented based on your authentication system
        return localStorage.getItem('authToken') || '';
    }

    getCurrentUserName() {
        // This should return the current user's name
        return localStorage.getItem('userName') || '';
    }

    getCurrentUserEmail() {
        // This should return the current user's email
        return localStorage.getItem('userEmail') || '';
    }

    showSuccess(message) {
        // Show success notification
        if (window.Swal) {
            Swal.fire({
                icon: 'success',
                title: 'Success!',
                text: message,
                timer: 3000,
                showConfirmButton: false
            });
        } else {
            alert(message);
        }
    }

    showError(message) {
        // Show error notification
        if (window.Swal) {
            Swal.fire({
                icon: 'error',
                title: 'Error!',
                text: message
            });
        } else {
            alert('Error: ' + message);
        }
    }

    showWarning(message) {
        // Show warning notification
        if (window.Swal) {
            Swal.fire({
                icon: 'warning',
                title: 'Warning',
                text: message,
                timer: 5000,
                showConfirmButton: false
            });
        } else {
            alert('Warning: ' + message);
        }
    }
}

// Initialize wallet system when DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    window.walletSystem = new WalletSystem();
});

// Global function to show payment options (for integration with existing toll payment flows)
window.showPaymentOptions = function(amount, tollPlazaId, vehicleId, description) {
    if (window.walletSystem) {
        window.walletSystem.createPaymentOptionsModal(amount, tollPlazaId, vehicleId, description);
    } else {
        console.error('Wallet system not initialized');
    }
};

// Global function to check wallet balance
window.checkWalletBalance = function(requiredAmount) {
    if (window.walletSystem) {
        return window.walletSystem.currentBalance >= requiredAmount;
    }
    return false;
};