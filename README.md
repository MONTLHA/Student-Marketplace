# Student Marketplace (SMP)

A native Android mobile e-commerce platform designed specifically for university students to buy, sell, and trade textbooks, calculators, electronics, and campus supplies directly with peers.

---

## 📱 Features Overview

### 1. 🔐 User Authentication & Account Management
* **Firebase Auth Integration**: Secure sign-in and account registration.
* **Email Verification**: Ensures users verify their student email before accessing trading features.
* **Password Management**: Forgot password recovery and password update workflows.
* **Student Verification**: Displays verified student badges on profiles and product listings.

### 2. 🛍️ Product Discovery & Details
* **Category Filtering**: Seamlessly filter listings by *All Categories*, *Books*, *Electronics*, *Furniture*, and more.
* **Product Details Page**:
  * Item images, detailed condition ratings (*Like New*, *Good*, *New*).
  * Seller department and student verification badge.
  * Negotiable pricing tags.
* **Product Reviews**: Submit and view ratings and reviews for sellers and items.

### 3. 🛒 Shopping Cart
* Real-time item count and subtotal calculation.
* Line item quantity increment, decrement, and removal.
* Automated calculation of platform service fees (1.5%).

### 4. 💳 Multi-Step Checkout
Visual step-by-step checkout progress indicator:
1. **Order Review**: Item review, quantity checks, and subtotal breakdown.
2. **Campus Delivery**: Building selection (e.g., *North Campus Residence Hall B*, *Library Annex*), room number, contact phone, and special delivery instructions.
3. **Payment**: Choose between **Credit/Debit Card** or **Campus Credit** balance. Directs user to order details upon placement.

### 5. 📦 Order Tracking, Cancellation & History
* **Auto-Generated Order IDs**: Unique tracking codes created upon payment completion (e.g. `Order #AE-2023-0891`).
* **Order Details Page**: Complete summary of items ordered, delivery address, payment method, and real-time status.
* **Order Cancellation**: Allows buyers to cancel orders. Automatically updates product availability back to "available" in Firestore.
* **Order Received Action**: Mark orders as received to move them into completed status.
* **Order History**: Track all past orders with status tabs: *All Orders*, *Active*, *Completed*, and *Cancelled*.

### 6. 💬 Buyer-Seller Messaging
* Direct in-app chat interface between student buyers and sellers.
* Product inquiry banner showing item title and price (`R13,200`).
* Online availability indicators, timestamped message bubbles, and read receipts (`✔✔`).

### 7. 🧭 Navigation
* Standardized 5-tab Bottom Navigation bar (**Home**, **Categories**, **Sell**, **Message**, **Account**).

---

## 🛠️ Tech Stack & Architecture

* **Language**: Kotlin
* **UI & Design System**: Native Android XML, Material Design 3 (`com.google.android.material`), `ConstraintLayout`, `RecyclerView`, `NestedScrollView`.
* **Backend Services**:
  * **Firebase Authentication**: User identity management.
  * **Cloud Firestore**: Real-time database for products, orders, and user data.
* **Build System**: Gradle (Kotlin DSL `build.gradle.kts`), AGP 8.8+
* **Target SDK**: Android 35 (Android 15) / Minimum SDK: 24 (Android 7.0)

---

## 📂 Project Structure

```
app/src/main/
├── java/com/example/smp_browse/
│   ├── MainActivity.kt                      # Main marketplace feed & product discovery
│   ├── ProductDetailsActivity.kt            # Item details, condition, and seller info
│   ├── CartActivity.kt & CartManager.kt     # Shopping cart state and calculations
│   ├── CheckoutActivity.kt                  # Multi-step checkout controller
│   ├── OrderReviewFragment.kt               # Checkout Step 1: Review items
│   ├── DeliveryFragment.kt & DeliveryInfo.kt # Checkout Step 2: Campus delivery info
│   ├── PaymentFragment.kt                   # Checkout Step 3: Card / Campus Credit
│   ├── OrderDetailsCancellationActivity.kt  # Order summary, cancellation & confirmation
│   ├── OrderHistoryActivity.kt              # Historical order status tracking
│   ├── MessagingActivity.kt                 # In-app chat between buyer & seller
│   ├── BottomNavigationActivity.kt          # 5-tab bottom navigation
│   └── Auth Activities                      # Login, Register, Forgot/Update Password, Email Verification
└── res/
    ├── layout/                              # Activity and Fragment layout XMLs
    ├── drawable/                            # Icons, custom shapes, and product vector graphic samples
    ├── menu/                                # Bottom navigation menu specifications
    └── color/                               # Active / inactive state color selectors
```

---

## 🚀 Getting Started

1. **Clone the repository**:
   ```bash
   git clone https://github.com/your-repo/student-marketplace.git
   ```
2. **Open in Android Studio**:
   Open Android Studio (Ladybug or later) and import the project root directory.
3. **Configure Firebase**:
   Ensure `app/google-services.json` is present with valid Firebase credentials for Auth and Firestore.
4. **Build & Run**:
   Select the `:app` module and press **Run (Shift+F10)** on an emulator or physical Android device running API 24+.
