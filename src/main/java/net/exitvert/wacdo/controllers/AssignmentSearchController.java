package net.exitvert.wacdo.controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.NetworkAssignmentSummary;
import net.exitvert.wacdo.views.FilterDates;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry point of the screen of the assignments of the whole network.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: which assignments are visible and how they are filtered is decided by
 * {@link AssignmentService}.
 *
 * <p>The screen is read-only: an assignment is changed from the restaurant or from the
 * collaborator it belongs to, not from the transversal view of the network.
 */
@Controller
public class AssignmentSearchController {

    private final AssignmentService assignmentService;

    private final JobPositionService jobPositionService;

    /**
     * Builds the controller of the screen of the assignments of the network.
     *
     * @param assignmentService  the service holding the rules of the assignments
     * @param jobPositionService the service holding the rules of the job positions
     */
    public AssignmentSearchController(AssignmentService assignmentService, JobPositionService jobPositionService) {
        this.assignmentService = assignmentService;
        this.jobPositionService = jobPositionService;
    }

    /**
     * Displays the assignments of the whole network, filtered and paginated.
     *
     * @param employeeName searched in the name of the collaborator, ignored when blank
     * @param jobPosition title of the chosen job position, ignored when blank
     * @param startDate   the date the assignment started on, ignored when blank
     * @param endDate     the date the assignment ended on, ignored when blank
     * @param city        searched in the city of the restaurant, ignored when blank
     * @param restaurant  searched in the name of the restaurant, ignored when blank
     * @param page        zero-based index of the requested page, negative values are read as the
     *                    first page
     * @param model       the model of the view
     * @return the name of the template of the listing
     */
    @GetMapping("/affectations")
    public String search(@RequestParam(required = false) String employeeName,
            @RequestParam(required = false) String jobPosition,
            @RequestParam(required = false) String startDate, @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String city, @RequestParam(required = false) String restaurant,
            @RequestParam(defaultValue = "0") int page, Model model) {

        Page<NetworkAssignmentSummary> results = assignmentService.findNetworkAssignments(employeeName,
                jobPosition, FilterDates.parse(startDate), FilterDates.parse(endDate), city, restaurant, page);

        model.addAttribute("assignments", results.getContent());
        model.addAttribute("page", results.getNumber());
        model.addAttribute("totalPages", results.getTotalPages());
        model.addAttribute("totalElements", results.getTotalElements());
        model.addAttribute("panel", filterPanel(employeeName, jobPosition, startDate, endDate, city, restaurant));
        model.addAttribute("jobPositionTitles", jobPositionService.findAllTitles());

        return "assignments/search";
    }

    /**
     * Builds the filter panel from the criteria currently applied to the listing.
     *
     * @param employeeName the criterion applied to the name of the collaborator
     * @param jobPosition the criterion applied to the job positions
     * @param startDate   the criterion applied to the start date
     * @param endDate     the criterion applied to the end date
     * @param city        the criterion applied to the city of the restaurant
     * @param restaurant  the criterion applied to the name of the restaurant
     * @return the panel the listing renders
     */
    private FilterPanel filterPanel(String employeeName, String jobPosition, String startDate, String endDate,
            String city, String restaurant) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("employeeName", employeeName);
        criteria.put("jobPosition", jobPosition);
        criteria.put("city", city);
        criteria.put("restaurant", restaurant);
        criteria.put("startDate", startDate);
        criteria.put("endDate", endDate);
        return new FilterPanel("/affectations", criteria);
    }
}
