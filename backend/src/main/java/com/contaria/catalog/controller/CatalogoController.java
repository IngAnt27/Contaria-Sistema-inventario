package com.contaria.catalog.controller;

import com.contaria.catalog.dto.CatalogoDtos.*;
import com.contaria.catalog.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    // --- Categorías ---
    @GetMapping("/categorias")
    public List<CategoriaResponse> listarCategorias() {
        return catalogoService.listarCategorias();
    }

    @PostMapping("/categorias")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<CategoriaResponse> crearCategoria(@Valid @RequestBody CategoriaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearCategoria(req));
    }

    // --- Unidades de medida ---
    @GetMapping("/unidades")
    public List<UnidadMedidaResponse> listarUnidades() {
        return catalogoService.listarUnidades();
    }

    @PostMapping("/unidades")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<UnidadMedidaResponse> crearUnidad(@Valid @RequestBody UnidadMedidaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearUnidad(req));
    }

    // --- Atributos dinámicos ---
    @GetMapping("/atributos")
    public List<AtributoResponse> listarAtributos() {
        return catalogoService.listarAtributos();
    }

    @PostMapping("/atributos")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<AtributoResponse> crearAtributo(@Valid @RequestBody AtributoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearAtributo(req));
    }

    // --- Listas de precios ---
    @GetMapping("/listas-precios")
    public List<ListaPrecioResponse> listarListasPrecios() {
        return catalogoService.listarListasPrecios();
    }

    @PostMapping("/listas-precios")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<ListaPrecioResponse> crearListaPrecio(@Valid @RequestBody ListaPrecioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearListaPrecio(req));
    }

    // --- Productos y Presentaciones ---
    @GetMapping("/productos")
    public List<ProductoResponse> listarProductos(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Long categoriaId
    ) {
        return catalogoService.listarProductos(q, categoriaId);
    }

    @GetMapping("/productos/{id}")
    public ProductoResponse obtenerProducto(@PathVariable Long id) {
        return catalogoService.obtenerProducto(id);
    }

    @PostMapping("/productos")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<ProductoResponse> crearProducto(@Valid @RequestBody ProductoCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearProducto(req));
    }

    @PutMapping("/productos/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ProductoResponse actualizarProducto(
        @PathVariable Long id,
        @Valid @RequestBody ProductoUpdateRequest req
    ) {
        return catalogoService.actualizarProducto(id, req);
    }

    @DeleteMapping("/productos/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Void> desactivarProducto(@PathVariable Long id) {
        catalogoService.desactivarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/productos/{id}/presentaciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<ProductoResponse> agregarPresentacion(
        @PathVariable Long id,
        @Valid @RequestBody PresentacionRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.agregarPresentacion(id, req));
    }

    // --- Búsqueda rápida POS ---
    @GetMapping("/pos/buscar")
    public List<PosProductoItem> buscarParaPos(
        @RequestParam String q,
        @RequestParam(required = false) Long listaPrecioId
    ) {
        return catalogoService.buscarParaPos(q, listaPrecioId);
    }
}
