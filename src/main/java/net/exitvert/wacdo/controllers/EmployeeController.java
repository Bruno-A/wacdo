package net.exitvert.wacdo.controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry points of the collaborator screens.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: which collaborators are visible and how they are filtered is decided by
 * {@link EmployeeService}.
 */
@Controller
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/employees")
    public String list(@RequestParam(required = false) String lastName,
            @RequestParam(required = false) String firstName, @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "0") int page, Model model) {

        Page<EmployeeSummary> results = employeeService.search(lastName, firstName, email, page);

        model.addAttribute("employees", results.getContent());
        model.addAttribute("page", results.getNumber());
        model.addAttribute("totalPages", results.getTotalPages());
        model.addAttribute("totalElements", results.getTotalElements());
        model.addAttribute("panel", filterPanel(lastName, firstName, email));
        return "employees/list";
    }

    /** Builds the filter panel from the criteria currently applied to the listing. */
    private FilterPanel filterPanel(String lastName, String firstName, String email) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("lastName", lastName);
        criteria.put("firstName", firstName);
        criteria.put("email", email);
        return new FilterPanel("/employees", criteria);
    }
}
