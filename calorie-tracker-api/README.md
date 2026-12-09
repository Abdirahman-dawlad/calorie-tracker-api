# Calorie Tracker (Spring Boot + Thymeleaf + MySQL + OpenAI + Spring Security)

## Run in IntelliJ IDEA
1. File > Open > select this folder (the pom.xml). Wait for Maven to import (reload Maven if needed).
2. Make sure MySQL is running. The database `calorie_tracker` is created automatically.
3. Run > Edit Configurations > CalorieTrackerApplication > Environment variables:
   `DB_PASSWORD=your_mysql_password;OPENAI_API_KEY=sk-...`
4. Run the app, open http://localhost:8080 -> you are redirected to /login.
5. Click Register, create an account, log in, upload a meal photo.

Each user only sees their own meals. Meals created before login was added have no owner and are not shown.
