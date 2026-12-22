# Anti-Gaspillage – Food Sharing

### Android Application for Food Waste Reduction and Donation

## 1. Project Overview

**Anti-Gaspillage – Food Sharing** is a personal initiative proposed within the framework of an academic project. It consists of developing an Android mobile application aimed at reducing food waste by connecting restaurants, citizens, and charitable associations.

The application provides a digital platform that allows restaurants to publish their surplus food, citizens to discover and reserve available meals, and associations to collect food donations and distribute them to people in need.

This project aims to combine mobile technology with social responsibility by promoting food sharing, solidarity, and sustainable consumption.

## 2. Project Objectives

The main objectives of this project are:

- Reduce food waste and promote responsible food consumption.
- Encourage food donation and social solidarity.
- Connect restaurants, citizens, and charitable associations.
- Facilitate the management of surplus food and reservations.
- Improve access to available food offers through geolocation.
- Contribute to sustainable development and environmental protection.

## 3. User Roles and Functionalities

The application provides four different user roles:

### 3.1 Restaurant

Restaurants can:

- Create and publish food offers.
- Add food descriptions, images, quantities, prices, and expiration dates.
- Modify or delete their offers.
- Manage incoming reservations.
- Monitor the availability of food products.

### 3.2 Citizen (User)

Citizens can:

- Create an account and log in.
- Browse available food offers.
- Search and filter offers.
- Discover nearby restaurants using GPS.
- Reserve available meals.
- Track reservation status.

### 3.3 Association

Associations can:

- Browse available food donation offers.
- Reserve surplus food from restaurants.
- Organize food collection and distribution.
- Manage donation reservations.
- Participate in reducing food waste through charitable actions.

### 3.4 Administrator (Admin)

The administrator is responsible for:

- Managing user accounts.
- Managing restaurants and associations.
- Monitoring food offers.
- Managing reservations.
- Supervising application activities.
- Ensuring proper platform administration.

## 4. Technologies and Tools

| Technology | Purpose |
|---|---|
| Android Studio | Android development environment |
| Java | Application programming language |
| XML | User interface design |
| Firebase Authentication | User authentication and account management |
| Cloud Firestore | Cloud database management |
| Firebase Storage | Food image storage |
| Room Database (SQLite) | Local data persistence |
| GPS | User geolocation |
| Google Maps API | Map integration and location display |
| Camera | Food image capture |
| Notifications | Reservation and offer notifications |

## 5. Application Architecture

The application is organized into several logical layers:

- **Presentation Layer:** Android Activities, Fragments, and XML layouts.
- **Business Logic Layer:** Application services, operations, and role management.
- **Data Layer:** Firebase services and Room Database.
- **Location Services:** GPS and Google Maps integration.
- **Device Services:** Camera and notification management.

This structure aims to facilitate code organization, maintainability, and future improvements.

## 6. Installation and Configuration

### 6.1 Open the Project

1. Open Android Studio.
2. Select **Open**.
3. Choose the `AntiGaspillage` project directory.
4. Wait for Gradle Sync to complete.
5. Resolve any dependency or configuration errors if necessary.

### 6.2 Firebase Configuration

1. Access [Firebase Console](https://console.firebase.google.com/).
2. Create a new Firebase project.
3. Add an Android application.
4. Set the application package name to:

   `com.example.antigaspi`

5. Download the `google-services.json` configuration file.
6. Place the file inside the `app/` directory.

### 6.3 Enable Firebase Services

From Firebase Console:

- Activate Firebase Authentication.
- Enable the Email/Password authentication provider.
- Create a Cloud Firestore database.
- Configure Firebase Storage for image uploads.

### 6.4 Firestore Security Rules

For initial development and authenticated testing, the following temporary rules can be used:

```javascript
rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```

These rules are intended exclusively for initial testing. They must be replaced with secure, role-based Firestore Security Rules before production deployment.

### 6.5 Administrator Account Configuration

To configure an administrator account:

1. Create an account using Firebase Authentication.
2. Open Cloud Firestore.
3. Access the `users` collection.
4. Locate the document corresponding to the administrator's UID.
5. Set the `role` field to `admin`.

The application supports the following roles:

| Role | Description |
|---|---|
| `user` | Citizen |
| `association` | Charitable association |
| `restaurant` | Restaurant |
| `admin` | Administrator |

Administrator privileges must be protected through appropriate authorization rules.

### 6.6 GPS Testing with Android Emulator

To test geolocation functionality:

1. Launch the Android Emulator.
2. Open the Extended Controls menu.
3. Select **Location**.
4. Enter the desired geographic coordinates or choose a location on the map.
5. Apply the selected location.
6. Test the application's location-based features.

## 7. Main Application Features

The planned application features include:

- User registration and authentication.
- Role-based access control.
- Food offer creation and management.
- Food search and filtering.
- Meal reservation management.
- Food donation management.
- Geolocation and nearby offers.
- Google Maps integration.
- Camera integration and image uploads.
- Notifications and reservation updates.
- Local database storage.
- Data synchronization between local and cloud databases.
- Administrator dashboard.

## 8. Database Management

The project integrates two database solutions:

**Cloud Firestore**
- Stores user information.
- Manages food offers.
- Stores reservation information.
- Supports cloud-based data access.

**Room Database (SQLite)**
- Provides local data persistence.
- Supports offline access to selected application data.
- Facilitates synchronization with Firebase when connectivity is available.

## 9. Security and Access Management

The application aims to ensure secure access through:

- Firebase Authentication.
- Role-based authorization.
- Firestore Security Rules.
- Controlled access to application functionalities.
- Appropriate protection of user information.

## 10. Testing Strategy

The application will be tested using different user accounts:

| Test Account | Testing Objective |
|---|---|
| Restaurant | Create, modify, and manage food offers |
| Citizen | Search for and reserve food |
| Association | Reserve and manage food donations |
| Administrator | Manage users, offers, and reservations |

Additional testing will cover authentication, geolocation, image uploads, notifications, and database synchronization.

## 11. Development Team

This academic project is developed by:

- **Sywar Ajbouni**
- **Kbayer Takwa**

## 12. Project Status

**Status:** In Development

The application is being developed progressively. Its functionalities will be implemented, tested, and improved throughout the project lifecycle.

## 13. Expected Impact

Anti-Gaspillage aims to provide a practical technological solution to food waste by facilitating the redistribution of surplus food.

Through collaboration between restaurants, citizens, and charitable associations, the project promotes social solidarity, responsible consumption, and environmental sustainability.

## 14. Academic Project Statement

This application represents a personal project proposal developed within the framework of an academic project. It is intended to apply and strengthen practical skills in Android development, database management, cloud technologies, and mobile application design while addressing a real-world social and environmental issue.

---

**Developed by Sywar Ajbouni and Kbayer Takwa**

**Academic Project – Anti-Gaspillage: Food Sharing**
