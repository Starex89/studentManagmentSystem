package studentmanagementsystem.models;

public class Student {
    private int id;
    private String name;
    private String email;
    private int age;
    private int courseNumber;  // Изменили String на int

    public Student() {}

    public Student(String name, String email, int age, int courseNumber) {  // Изменили
        this.name = name;
        this.email = email;
        this.age = age;
        this.courseNumber = courseNumber;
    }

    // Геттеры и сеттеры
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public int getCourseNumber() { return courseNumber; }
    public void setCourseNumber(int courseNumber) { this.courseNumber = courseNumber; }

    @Override
    public String toString() {
        return String.format("ID: %d, Имя: %s, Email: %s, Возраст: %d, Курс: %d",
                id, name, email, age, courseNumber);
    }
}