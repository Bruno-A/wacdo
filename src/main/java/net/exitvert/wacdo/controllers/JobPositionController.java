package net.exitvert.wacdo.controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry points of the job position screens.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: which job positions are visible and how they are filtered is decided by
 * {@link JobPositionService}.
 */
@Controller
public class JobPositionController {

    private final JobPositionService jobPositionService;

    public JobPositionController(JobPositionService jobPositionService) {
        this.jobPositionService = jobPositionService;
    }

    @GetMapping("/job-positions")
    public String list(@RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") int page, Model model) {

        Page<JobPositionSummary> results = jobPositionService.search(title, page);

        model.addAttribute("jobPositions", results.getContent());
        model.addAttribute("page", results.getNumber());
        model.addAttribute("totalPages", results.getTotalPages());
        model.addAttribute("totalElements", results.getTotalElements());
        model.addAttribute("panel", filterPanel(title));
        return "job-positions/list";
    }

    /** Builds the filter panel from the criteria currently applied to the listing. */
    private FilterPanel filterPanel(String title) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("title", title);
        return new FilterPanel("/job-positions", criteria);
    }
}
