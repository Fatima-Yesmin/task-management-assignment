package com.taskmanager.controller;

import com.taskmanager.entity.Comment;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.TaskStatus;
import com.taskmanager.entity.User;
import com.taskmanager.repository.CommentRepository;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommentRepository commentRepository;

    @PostMapping("/create")
    public ResponseEntity<?> createTask(@RequestBody Task task, Authentication authentication) {
        String currentUsername = authentication.getName();
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Error: User not found in database."));

        task.setUser(user);
        task.setCreatedBy(currentUsername);

        if (task.getStatus() == null) {
            task.setStatus(TaskStatus.PENDING);
        }

        Task savedTask = taskRepository.save(task);
        return ResponseEntity.ok(savedTask);
    }

    @GetMapping("/my-tasks")
    public ResponseEntity<Page<Task>> getMyTasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        Pageable pageable = PageRequest.of(page, size);


        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));

        if (isAdmin) {
            return ResponseEntity.ok(taskRepository.findAllByDeletedFalse(pageable));
        } else {
            String currentUsername = authentication.getName();
            return ResponseEntity.ok(taskRepository.findByCreatedByAndDeletedFalse(currentUsername, pageable));
        }
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateTaskStatus(@PathVariable Long id, @RequestParam TaskStatus status, Authentication authentication) {
        String currentUsername = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));

        return taskRepository.findById(id).map(task -> {
            if (!task.getCreatedBy().equals(currentUsername) && !isAdmin) {
                return ResponseEntity.status(403).body("Error: You cannot update someone else's task.");
            }

            if ((status == TaskStatus.APPROVED || status == TaskStatus.REJECTED) && !isAdmin) {
                return ResponseEntity.status(403).body("Error: Only Admins can approve or reject tasks.");
            }

            if (isAdmin && (status == TaskStatus.APPROVED || status == TaskStatus.REJECTED)) {
                if (task.getStatus() != TaskStatus.COMPLETED) {
                    return ResponseEntity.badRequest().body("Error: Tasks must be COMPLETED first.");
                }
            }

            task.setStatus(status);
            task.setUpdatedBy(currentUsername);
            return ResponseEntity.ok(taskRepository.save(task));
        }).orElse(ResponseEntity.notFound().build());
    }


    @PreAuthorize("hasAuthority('ADMIN') or hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTask(@PathVariable Long id) {
        return taskRepository.findById(id).map(task -> {
            task.setDeleted(true);
            taskRepository.save(task);
            return ResponseEntity.ok("Task soft-deleted successfully by Admin!");
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<?> addComment(@PathVariable Long id, @RequestBody String content, Authentication authentication) {
        return taskRepository.findById(id).map(task -> {
            Comment comment = new Comment();
            comment.setContent(content);
            comment.setUsername(authentication.getName());
            comment.setTask(task);
            commentRepository.save(comment);
            return ResponseEntity.ok("Comment added successfully!");
        }).orElse(ResponseEntity.notFound().build());
    }
}