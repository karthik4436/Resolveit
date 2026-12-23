package com.helpdesk.controller;
import com.helpdesk.service.TicketService;
import com.helpdesk.repository.UserRepository;
import com.helpdesk.entity.Role;
import com.helpdesk.dto.StatusUpdateRequest;
import com.helpdesk.exception.ResourceNotFoundException;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.Map;
@RestController
@RequestMapping("/api")
public class WorkflowController {
 private final TicketService service; private final UserRepository users;
 public WorkflowController(TicketService service, UserRepository users){this.service=service;this.users=users;}
 @GetMapping("/admin/technicians") public Object technicians(){return users.findAll().stream().filter(u->u.getRole()==Role.TECHNICIAN).map(u->Map.of("id",u.getId(),"name",u.getName())).toList();}
 @PutMapping("/admin/technicians/{id}") public void promote(@PathVariable Long id){var u=users.findById(id).orElseThrow(()->new ResourceNotFoundException("User not found")); if(u.getRole()==Role.USER){u.setRole(Role.TECHNICIAN);users.save(u);}}
 @GetMapping("/admin/users") public Object users(){return users.findAll().stream().map(u->Map.of("id",u.getId(),"name",u.getName(),"role",u.getRole())).toList();}
 @PutMapping("/admin/tickets/{id}/assign/{tech}") public Object assign(@PathVariable Long id,@PathVariable Long tech){return service.assign(id,tech);}
 @GetMapping("/technician/tickets") public Object assigned(Principal p){return service.assigned(p.getName());}
 @PutMapping("/technician/tickets/{id}/status") public Object status(Principal p,@PathVariable Long id,@jakarta.validation.Valid @RequestBody StatusUpdateRequest r){return service.technicianStatus(p.getName(),id,r.status());}
}
