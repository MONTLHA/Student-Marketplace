Student Marketplace is a native Android app prototype for browsing and purchasing second-hand items in a campus community. The project uses Kotlin and Android XML layouts, with Firebase Authentication and Cloud Firestore integrations for account and selected marketplace data.

## Features

- **Accounts:** Register with an institutional-style email address (`.edu`, `.ac.za`, or `.edu.za`), verify the email, sign in, reset a password, and update a password.
- **Browse:** View a two-column product grid, search by product title or seller name, and filter by books, electronics, and furniture.
- **Product details:** See a listing’s price, condition, description, seller, and reviews.
- **Cart:** Add and remove listings, adjust quantities, and view a subtotal, a 1.5% platform fee, and a total. Prices are displayed in South African rand (`R`).
- **Checkout:** Review cart items, enter campus delivery details, and select a card or Campus Credit option.
- **Orders:** Place orders in Firestore, view order history and status filters, and open order details to mark an order received or cancel it.
- **Reviews:** Submit a 1–5 star rating and comment for a product, optionally anonymously. Reviews are stored in Firestore.

## Current implementation notes

This repository is a prototype, not a complete production marketplace:

- The browse catalog is currently five hard-coded sample products; it is not loaded from Firestore. Category filters and search operate on that sample list.
- The cart is held in memory and is cleared when the app process ends.
- Checkout displays card fields, but does not validate card details or connect to a payment processor. Campus Credit is a selectable option, but no balance is charged or checked.
- Delivery buildings come from a fixed in-app list.
- Order history uses Firestore when available, but displays sample orders when the query returns no results or fails. For signed-out users, the current query reads the `orders` collection without a buyer filter.
- The bottom-navigation screen is only partially wired: Home, Message, and Account have destinations; Categories and Sell do not yet have implemented destinations. The messaging screen is a layout without messaging behavior.
- Product image URLs are loaded with Glide. Sample products use generated Picsum URLs as a fallback.

## Technology

- Kotlin and Android Views with XML layouts
- Android Gradle Plugin 9.0.0 and Gradle 9.5.0
- AndroidX, Material Components, and Glide
- Firebase Authentication and Cloud Firestore
- Minimum Android SDK: 24
- Compile and target Android SDK: 35

## Getting started

### Requirements

- Android Studio with Android SDK Platform 35 installed
- JDK 17 or newer
- A Firebase project with **Email/Password Authentication** and **Cloud Firestore** configured

The app uses the Google Services Gradle plugin. Configure the Firebase Android app for the application ID `com.example.smp_browse` and provide its `google-services.json` in the `app/` directory. Configure Firestore security rules for the app’s `orders`, `products`, and `reviews` collections before using shared or production data.

### Build and test
