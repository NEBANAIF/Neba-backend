package com.neba.controller;

import com.neba.model.Product;
import com.neba.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    // ── Role helper ──────────────────────────────────────────────
    // Cost is admin-only business data — workers have no concern with it,
    // so it's stripped from every response (not just hidden in the UI).
    private boolean isWorker() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_WORKER"::equals);
    }

    // Returns a copy of the product with cost nulled out — never mutates the
    // original entity, since GET results are shared Caffeine-cached objects.
    private Product maskCost(Product p) {
        return (p == null || !isWorker()) ? p : p.withoutCost();
    }

    private List<Product> maskCost(List<Product> products) {
        if (!isWorker()) return products;
        return products.stream().map(this::maskCost).collect(Collectors.toList());
    }

    // GET /api/products
    @GetMapping
    public ResponseEntity<List<Product>> getAll() {
        return ResponseEntity.ok(maskCost(productService.getAll()));
    }

    // GET /api/products/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Product> getById(@PathVariable Long id) {
        return ResponseEntity.ok(maskCost(productService.getById(id)));
    }

    // GET /api/products/search?keyword=camera
    @GetMapping("/search")
    public ResponseEntity<List<Product>> search(@RequestParam String keyword) {
        return ResponseEntity.ok(maskCost(productService.search(keyword)));
    }

    // GET /api/products/low-stock
    @GetMapping("/low-stock")
    public ResponseEntity<List<Product>> getLowStock() {
        return ResponseEntity.ok(maskCost(productService.getLowStock()));
    }

    // GET /api/products/out-of-stock
    @GetMapping("/out-of-stock")
    public ResponseEntity<List<Product>> getOutOfStock() {
        return ResponseEntity.ok(maskCost(productService.getOutOfStock()));
    }

    // POST /api/products
    // Workers can create products, but any cost they send (or a crafted
    // request from outside the UI) is ignored — cost is admin-set only.
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Product product) {
        try {
            if (isWorker()) product.setCost(null);
            return ResponseEntity.ok(maskCost(productService.create(product)));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // PUT /api/products/{id}
    // Workers cannot change cost — whatever value they submit is dropped so
    // the existing admin-set cost is preserved untouched.
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Product product) {
        try {
            if (isWorker()) product.setCost(null);
            return ResponseEntity.ok(maskCost(productService.update(id, product)));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // POST /api/products/{id}/adjust-stock?quantity=10&reason=Restock&user=Admin
    @PostMapping("/{id}/adjust-stock")
    public ResponseEntity<?> adjustStock(
            @PathVariable Long id,
            @RequestParam int quantity,
            @RequestParam(defaultValue = "Stock adjustment") String reason,
            @RequestParam(defaultValue = "Admin") String user) {
        try {
            return ResponseEntity.ok(maskCost(productService.adjustStock(id, quantity, reason, user)));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Backward compatible: POST /api/products/{id}/add-stock
    @PostMapping("/{id}/add-stock")
    public ResponseEntity<?> addStock(
            @PathVariable Long id,
            @RequestParam int quantity,
            @RequestParam(defaultValue = "Stock addition") String reason,
            @RequestParam(defaultValue = "Admin") String user) {
        try {
            return ResponseEntity.ok(maskCost(productService.adjustStock(id, quantity, reason, user)));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // DELETE /api/products/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            productService.delete(id);
            return ResponseEntity.ok("Product deleted successfully");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}