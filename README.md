**Features**

**Accounts and security**
Register with full name, university email, password (minimum 6 characters) and an account type (Buyer or Seller).
Email/password login and Continue with Google.
Sign-up restricted to valid .edu.za university emails.
Email verification and a forgot-password flow.
Role-based access: AccountRoleManager gates buyer-only and seller-only screens.
Update password (current password, new password, confirm).
Profile settings: edit display name, show or hide email, show or hide student badge, sign out.

**Buying**
Discover home screen that loads available products from Firestore.
Search by product title or seller.
Category chips (All Categories, Books, Electronics, Furniture).
Product cards with condition tags (for example Like New, New) and a Negotiable tag.
Product details: image, price, title, condition, description and seller information (verified student badge and rating).
Message Seller straight from the product page.
Reviews and ratings: star rating, written review (up to 500 characters) and an option to post anonymously.
Report this listing with a reason and optional details.
Shopping cart with a quantity selector and remove option.
Three-step checkout: Review, Delivery, Payment.
Orders: view status, cancel an order, mark it as received and view history.

**Selling**
Seller Hub showing the seller's active listings with status, price and stock.
Create a listing: title (60 character limit), description, price (R), quantity, category, condition and a product photo (choose from gallery or take a photo).
Edit and delete your own listings.
Delivery Profile: default meetup location and an option to ship via Campus Mail.
Inventory and Stock report: number of listings, total units, low-stock items and out-of-stock items.
Sales and Analytics report: completed orders, units sold and total revenue from completed orders only.
Messaging
Buyer-seller inbox with chat threads tied to a product or order.
Administration (website)
Monitor users and listings.
Review reported listings.
Delete reported listings.
Remove problematic users.

**Tech stack**
Area	Technology
Mobile	Kotlin, Android Studio
Web (admin)	C#, ASP.NET Core Razor Pages, HTML, CSS, JavaScript, Visual Studio
Auth	Firebase Authentication (email/password, Google)
Database	Cloud Firestore
Images	Cloudinary

**Getting started**
Prerequisites
Android Studio and an Android device or emulator
Visual Studio with the ASP.NET workload
A Firebase project
A Cloudinary account
1. Clone the repository
bash
git clone <your-repository-url>
cd <repository-folder>
2. Set up Firebase
Create a project in the Firebase console.
Enable Authentication with the Email/Password and Google providers.
Create a Cloud Firestore database.
Register the Android app and download google-services.json.
Add your debug SHA-1 key in the Firebase settings so Google sign-in works.
3. Set up Cloudinary
Create a Cloudinary account.
Note your cloud name and the upload preset used by the app.
Add these values in the app configuration.

4. Run the Android app
Open the Android project in Android Studio.
Place google-services.json in the app/ folder.
Sync Gradle, then build and run.
5. Run the admin website
Open the web project in Visual Studio.
Add your Firebase configuration (project ID and credentials) to the web project settings.
Build and run.

**seller and shared pages:**
<img width="1080" height="2340" alt="205000" src="https://github.com/user-attachments/assets/e4b38460-a2fa-4ae3-a331-a36cd566a6c2" />
<img width="1080" height="2340" alt="Screenshot_20261116_095929_marketplace" src="https://github.com/user-attachments/assets/aca32c8f-71d4-4e21-9e26-e42cb52d908b" />
<img width="1080" height="2340" alt="Screenshot_20261116_095659_marketplace" src="https://github.com/user-attachments/assets/ddf67836-303b-4eb2-88f3-2675c580edb7" />
<img width="1080" height="2340" alt="Screenshot_20261116_095611_marketplace" src="https://github.com/user-attachments/assets/19f58d06-f9da-416d-9262-de19edc0a06c" />
<img width="1080" height="2340" alt="Screenshot_20261116_095559_marketplace" src="https://github.com/user-attachments/assets/355773f0-28ee-41c2-9c70-332cdedfff03" />
<img width="1080" height="2340" alt="Screenshot_20261116_095549_marketplace" src="https://github.com/user-attachments/assets/61ef1eac-d03e-4ff3-bf51-458a3f8caa4b" />
<img width="1080" height="2340" alt="Screenshot_20261116_095543_marketplace" src="https://github.com/user-attachments/assets/a54b9f4d-2d10-417e-8318-d48e82236571" />
<img width="1080" height="2340" alt="Screenshot_20261116_095539_marketplace" src="https://github.com/user-attachments/assets/c7f7c507-5be6-49fc-aaf8-44062da95050" />
<img width="1080" height="2340" alt="Screenshot_20261116_095521_marketplace" src="https://github.com/user-attachments/assets/427ef3d7-30a0-4607-9888-73f5a12b6421" />
<img width="1080" height="2340" alt="Screenshot_20261116_095513_marketplace" src="https://github.com/user-attachments/assets/bf31a608-521d-4c9b-b2b5-34fedb9f4ee5" />
<img width="1080" height="2340" alt="Screenshot_20261116_100151_marketplace" src="https://github.com/user-attachments/assets/2557eeb9-f2eb-4f97-bebb-d3160b9fe757" />
<img width="1080" height="2340" alt="Screenshot_20261116_100121_marketplace" src="https://github.com/user-attachments/assets/25ebc527-b7c3-4b11-a4dc-0838f35efdc5" />
<img width="1080" height="2340" alt="205014" src="https://github.com/user-attachments/assets/bc0bb346-752d-45bb-b95c-6aac1ef8d8e4" />
<img width="1080" height="2340" alt="205018" src="https://github.com/user-attachments/assets/9abee790-7a07-498e-9f33-6b4b20b578c0" />
<img width="1080" height="2340" alt="205016" src="https://github.com/user-attachments/assets/f3e93a68-05c6-4ae8-a620-9a620691590f" />
<img width="1080" height="2340" alt="205068" src="https://github.com/user-attachments/assets/821fc4fe-013c-42c7-81b1-5f6ac88f51d1" />
<img width="1080" height="2340" alt="205072" src="https://github.com/user-attachments/assets/e752df21-136b-4a7f-8dc0-247f56a61324" />
<img width="1080" height="2340" alt="205070" src="https://github.com/user-attachments/assets/ea956eac-4ec7-42d1-ad5e-0e399e7b1d12" />

**buyer pages:**
<img width="1080" height="2340" alt="205070" src="https://github.com/user-attachments/assets/64a07667-01b5-4f14-b5e2-4d91c8f86a44" />
<img width="1080" height="2340" alt="205068" src="https://github.com/user-attachments/assets/a724ce60-f914-4f36-b485-943885293ff7" />
<img width="1080" height="2340" alt="205050" src="https://github.com/user-attachments/assets/5261ea0e-62fd-4445-87bc-521abece782c" />
<img width="1080" height="2340" alt="205035" src="https://github.com/user-attachments/assets/1746ffb5-31ad-44e4-9ed9-89c658947745" />
<img width="1080" height="2340" alt="205045" src="https://github.com/user-attachments/assets/8d459816-ace6-433c-b436-53191ac2315e" />
<img width="1080" height="2340" alt="205037" src="https://github.com/user-attachments/assets/7d52c596-bacc-4586-a96a-45c703bbaf60" />
<img width="1080" height="2340" alt="205039" src="https://github.com/user-attachments/assets/ecd4b147-a6b9-4f2a-a893-c97c5e4db4af" />
<img width="1080" height="2340" alt="205033" src="https://github.com/user-attachments/assets/2e04f767-4bb0-4b4a-9536-1ae718486f34" />
<img width="1080" height="2340" alt="205041" src="https://github.com/user-attachments/assets/e6870ec2-a240-433f-b396-cc104a8560a4" />
<img width="1080" height="2340" alt="205031" src="https://github.com/user-attachments/assets/ee83b218-3837-456b-9b20-402d48c5a723" />
<img width="1080" height="2340" alt="205029" src="https://github.com/user-attachments/assets/2b15e4aa-79b1-4e8e-8d1e-38d9d216c2ab" />
<img width="1080" height="2340" alt="205043" src="https://github.com/user-attachments/assets/c6e8603b-2a19-4daf-949a-a2830697af3f" />
<img width="1080" height="2340" alt="205072" src="https://github.com/user-attachments/assets/3453a03e-519e-44c0-9075-fbb502ed7411" />


