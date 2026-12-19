package fileHandling;

import design.department.Department;
import java.util.ArrayList;
import java.util.List;

public class DepartmentFileHandler {
    private static final String FILE = "data/departments.csv";

    public List<Department> loadDepartments() {
        List<Department> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveDepartments(List<Department> departments) {
        List<String> lines = new ArrayList<>();
        for (Department d : departments) {
            lines.add(d.getId() + "," + FileHandler.clean(d.getName()));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private Department fromLine(String line) {
        String[] p = line.split(",", -1);
        return new Department(Integer.parseInt(p[0]), p[1]);
    }
}