/**
 * Wallet Real-time Balance Refresh System
 * Provides instant wallet balance updates after payments using Server-Sent Events (SSE)
 * 
 * This ensures that users see their updated wallet balance immediately after
 * making a payment, without needing to refresh the page.
 */

class WalletRealTimeRefresh {
    constructor() {
        this.sseEndpoint = '/api/sse/wallet-updates';
        this.refreshInterval = null;
        this.eventSource = null;
        this.lastEventId = null;
        this.reconnectAttempts = 0;
        this.maxReconnectAttempts = 5;
        this.reconnectDelay = 3000; // 3 seconds initial delay
        this.isConnected = false;
        
        // Initialize the system
        this.init();
    }
    
    /**
     * Initialize the real-time update system
     */
    init() {
        // Only initialize if the browser supports EventSource
        if (typeof EventSource !== 'undefined') {
            this.setupSSEConnection();
            this.setupFallbackPolling();
            this.setupEventListeners();
        } else {
            console.warn('SSE not supported by this browser. Falling back to polling.');
            this.setupFallbackPolling();
        }
    }
    
    /**
     * Set up the Server-Sent Events connection for real-time updates
     */
    setupSSEConnection() {
        try {
            // Close any existing connection
            if (this.eventSource) {
                this.eventSource.close();
            }
            
            const authToken = this.getAuthToken();
            const userId = this.getCurrentUserId();
            
            if (!userId) {
                console.warn('User ID not available for SSE connection');
                return;
            }
            
            // Create a new SSE connection with authentication
            this.eventSource = new EventSource(`${this.sseEndpoint}?userId=${userId}&token=${authToken}`);
            
            // Connection opened
            this.eventSource.onopen = (event) => {
                console.log('SSE Connection established for wallet updates');
                this.isConnected = true;
                this.reconnectAttempts = 0;
            };
            
            // Listen for wallet balance updates
            this.eventSource.addEventListener('wallet-balance-update', (event) => {
                try {
                    const data = JSON.parse(event.data);
                    this.lastEventId = event.lastEventId;
                    this.handleBalanceUpdate(data);
                } catch (error) {
                    console.error('Error processing SSE wallet update event:', error);
                }
            });
            
            // Listen for payment confirmation events
            this.eventSource.addEventListener('payment-confirmed', (event) => {
                try {
                    const data = JSON.parse(event.data);
                    this.lastEventId = event.lastEventId;
                    this.handlePaymentConfirmation(data);
                } catch (error) {
                    console.error('Error processing SSE payment confirmation event:', error);
                }
            });
            
            // General SSE errors
            this.eventSource.onerror = (event) => {
                console.error('SSE Connection Error:', event);
                this.isConnected = false;
                
                // Attempt to reconnect with exponential backoff
                if (this.reconnectAttempts < this.maxReconnectAttempts) {
                    const delay = this.reconnectDelay * Math.pow(2, this.reconnectAttempts);
                    console.log(`Attempting to reconnect SSE in ${delay}ms...`);
                    
                    setTimeout(() => {
                        this.reconnectAttempts++;
                        this.setupSSEConnection();
                    }, delay);
                } else {
                    console.warn('Max SSE reconnection attempts reached. Falling back to polling.');
                    this.setupFallbackPolling();
                }
            };
        } catch (error) {
            console.error('Error setting up SSE connection:', error);
            this.setupFallbackPolling();
        }
    }
    
    /**
     * Set up fallback polling for browsers that don't support SSE
     * or when SSE connection fails
     */
    setupFallbackPolling() {
        // Clear any existing interval
        if (this.refreshInterval) {
            clearInterval(this.refreshInterval);
        }
        
        // Poll for updates every 10 seconds
        this.refreshInterval = setInterval(() => {
            this.fetchWalletBalance();
        }, 10000);
        
        // Do an immediate fetch
        this.fetchWalletBalance();
    }
    
    /**
     * Set up event listeners for payment-related events
     */
    setupEventListeners() {
        // Listen for Razorpay payment success
        document.addEventListener('razorpay-payment-success', (event) => {
            this.fetchWalletBalance();
        });
        
        // Listen for wallet top-up completion
        document.addEventListener('wallet-topup-completed', (event) => {
            this.fetchWalletBalance();
        });
        
        // Listen for manual refresh requests
        document.addEventListener('refresh-wallet-balance', (event) => {
            this.fetchWalletBalance();
        });
    }
    
    /**
     * Handle a wallet balance update event
     */
    handleBalanceUpdate(data) {
        console.log('Received wallet balance update:', data);
        
        // Update the UI with the new balance
        this.updateBalanceDisplay(data);
        
        // Dispatch an event for other components to react to
        const event = new CustomEvent('walletBalanceUpdated', {
            detail: data
        });
        document.dispatchEvent(event);
    }
    
    /**
     * Handle a payment confirmation event
     */
    handlePaymentConfirmation(data) {
        console.log('Received payment confirmation:', data);
        
        // Update the UI with the new balance
        if (data.newBalance !== undefined) {
            this.updateBalanceDisplay({
                balance: data.newBalance
            });
        }
        
        // Show a notification if a payment was just confirmed
        if (data.status === 'SUCCESS' && window.Swal) {
            Swal.fire({
                icon: 'success',
                title: 'Payment Confirmed!',
                text: `Payment of ${this.formatCurrency(data.amount)} has been processed successfully.`,
                timer: 3000,
                showConfirmButton: false
            });
        }
        
        // Dispatch an event for other components to react to
        const event = new CustomEvent('paymentConfirmed', {
            detail: data
        });
        document.dispatchEvent(event);
    }
    
    /**
     * Fetch the latest wallet balance via API
     */
    async fetchWalletBalance() {
        try {
            const response = await fetch('/api/wallet/balance', {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.getAuthToken()}`
                }
            });
            
            if (response.ok) {
                const data = await response.json();
                this.handleBalanceUpdate(data);
            } else {
                console.error('Failed to fetch wallet balance:', response.status);
            }
        } catch (error) {
            console.error('Error fetching wallet balance:', error);
        }
    }
    
    /**
     * Update the wallet balance display in the UI
     */
    updateBalanceDisplay(data) {
        // Update any elements with class wallet-balance
        const balanceElements = document.querySelectorAll('.wallet-balance');
        balanceElements.forEach(element => {
            element.textContent = this.formatCurrency(data.balance || 0);
        });
        
        // Update any elements with class wallet-balance-formatted
        const formattedElements = document.querySelectorAll('.wallet-balance-formatted');
        formattedElements.forEach(element => {
            element.textContent = data.formattedBalance || this.formatCurrency(data.balance || 0);
        });
        
        // Update navbar wallet display if it exists
        const navWalletElement = document.getElementById('nav-wallet-balance');
        if (navWalletElement) {
            navWalletElement.innerHTML = `
                <i class="fas fa-wallet"></i> ${this.formatCurrency(data.balance || 0)}
            `;
        }
        
        // Update wallet balance card if it exists
        const balanceCard = document.getElementById('wallet-balance-card');
        if (balanceCard) {
            balanceCard.querySelectorAll('.balance-value').forEach(element => {
                element.textContent = this.formatCurrency(data.balance || 0);
            });
        }
        
        // Add a highlight effect to show the balance has been updated
        balanceElements.forEach(element => {
            element.classList.add('balance-updated');
            setTimeout(() => {
                element.classList.remove('balance-updated');
            }, 2000);
        });
    }
    
    /**
     * Format a number as currency (₹)
     */
    formatCurrency(amount) {
        return '₹' + parseFloat(amount || 0).toFixed(2);
    }
    
    /**
     * Get the current user's authentication token
     */
    getAuthToken() {
        return localStorage.getItem('authToken') || '';
    }
    
    /**
     * Get the current user's ID
     */
    getCurrentUserId() {
        return localStorage.getItem('userId') || '';
    }
    
    /**
     * Manually trigger a wallet balance refresh
     */
    refreshBalance() {
        this.fetchWalletBalance();
    }
    
    /**
     * Clean up when the component is destroyed
     */
    destroy() {
        if (this.eventSource) {
            this.eventSource.close();
        }
        
        if (this.refreshInterval) {
            clearInterval(this.refreshInterval);
        }
    }
}

// Initialize the real-time refresh system when the DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    // Add custom CSS for balance update animation
    const style = document.createElement('style');
    style.textContent = `
        .balance-updated {
            animation: balance-highlight 2s ease-in-out;
        }
        
        @keyframes balance-highlight {
            0% { color: inherit; }
            30% { color: #28a745; font-weight: bold; }
            100% { color: inherit; }
        }
    `;
    document.head.appendChild(style);
    
    // Create the real-time refresh instance
    window.walletRealTimeRefresh = new WalletRealTimeRefresh();
});

// Global function to manually refresh the wallet balance
window.refreshWalletBalance = function() {
    if (window.walletRealTimeRefresh) {
        window.walletRealTimeRefresh.refreshBalance();
    } else {
        console.error('Wallet real-time refresh system not initialized');
    }
};