package com.contaria.catalog.service;

import com.contaria.catalog.dto.CatalogoDtos.*;
import com.contaria.catalog.entity.*;
import com.contaria.catalog.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class CatalogoService {

    private final CategoriaRepository categoriaRepo;
    private final UnidadMedidaRepository unidadRepo;
    private final DefinicionAtributoRepository atributoRepo;
    private final ListaPrecioRepository listaPrecioRepo;
    private final ProductoRepository productoRepo;
    private final ProductoPresentacionRepository presentacionRepo;

    public CatalogoService(
        CategoriaRepository categoriaRepo,
        UnidadMedidaRepository unidadRepo,
        DefinicionAtributoRepository atributoRepo,
        ListaPrecioRepository listaPrecioRepo,
        ProductoRepository productoRepo,
        ProductoPresentacionRepository presentacionRepo
    ) {
        this.categoriaRepo = categoriaRepo;
        this.unidadRepo = unidadRepo;
        this.atributoRepo = atributoRepo;
        this.listaPrecioRepo = listaPrecioRepo;
        this.productoRepo = productoRepo;
        this.presentacionRepo = presentacionRepo;
    }

    // --- Catálogos Auxiliares ---
    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarCategorias() {
        return categoriaRepo.findByActivoTrueOrderByNombreAsc().stream()
            .map(c -> new CategoriaResponse(
                c.getId(),
                c.getNombre(),
                c.getCategoriaPadre() != null ? c.getCategoriaPadre().getId() : null
            ))
            .toList();
    }

    @Transactional
    public CategoriaResponse crearCategoria(CategoriaRequest req) {
        Categoria c = new Categoria();
        c.setNombre(req.nombre().trim());
        if (req.categoriaPadreId() != null) {
            Categoria padre = categoriaRepo.findById(req.categoriaPadreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría padre no encontrada"));
            c.setCategoriaPadre(padre);
        }
        Categoria guardada = categoriaRepo.save(c);
        return new CategoriaResponse(
            guardada.getId(),
            guardada.getNombre(),
            guardada.getCategoriaPadre() != null ? guardada.getCategoriaPadre().getId() : null
        );
    }

    @Transactional(readOnly = true)
    public List<UnidadMedidaResponse> listarUnidades() {
        return unidadRepo.findByActivoTrueOrderByNombreAsc().stream()
            .map(u -> new UnidadMedidaResponse(u.getId(), u.getNombre(), u.getAbreviatura(), u.isPermiteDecimales()))
            .toList();
    }

    @Transactional
    public UnidadMedidaResponse crearUnidad(UnidadMedidaRequest req) {
        UnidadMedida u = new UnidadMedida();
        u.setNombre(req.nombre().trim());
        u.setAbreviatura(req.abreviatura().trim());
        u.setPermiteDecimales(req.permiteDecimales());
        UnidadMedida guardada = unidadRepo.save(u);
        return new UnidadMedidaResponse(
            guardada.getId(), guardada.getNombre(), guardada.getAbreviatura(), guardada.isPermiteDecimales()
        );
    }

    @Transactional(readOnly = true)
    public List<AtributoResponse> listarAtributos() {
        return atributoRepo.findByActivoTrueOrderByEtiquetaAsc().stream()
            .map(a -> new AtributoResponse(
                a.getId(), a.getCodigo(), a.getEtiqueta(), a.getTipoDato(), a.getOpciones(), a.isRequerido()
            ))
            .toList();
    }

    @Transactional
    public AtributoResponse crearAtributo(AtributoRequest req) {
        DefinicionAtributo a = new DefinicionAtributo();
        a.setCodigo(req.codigo().trim().toLowerCase());
        a.setEtiqueta(req.etiqueta().trim());
        a.setTipoDato(req.tipoDato());
        a.setOpciones(req.opciones() != null ? req.opciones() : new ArrayList<>());
        a.setRequerido(req.requerido());
        DefinicionAtributo guardado = atributoRepo.save(a);
        return new AtributoResponse(
            guardado.getId(), guardado.getCodigo(), guardado.getEtiqueta(),
            guardado.getTipoDato(), guardado.getOpciones(), guardado.isRequerido()
        );
    }

    @Transactional(readOnly = true)
    public List<ListaPrecioResponse> listarListasPrecios() {
        return listaPrecioRepo.findByActivoTrueOrderByIdAsc().stream()
            .map(l -> new ListaPrecioResponse(l.getId(), l.getNombre(), l.isEsDefault()))
            .toList();
    }

    @Transactional
    public ListaPrecioResponse crearListaPrecio(ListaPrecioRequest req) {
        ListaPrecio l = new ListaPrecio();
        l.setNombre(req.nombre().trim());
        l.setEsDefault(req.esDefault());
        ListaPrecio guardada = listaPrecioRepo.save(l);
        return new ListaPrecioResponse(guardada.getId(), guardada.getNombre(), guardada.isEsDefault());
    }

    // --- Productos, Presentaciones y Precios ---
    @Transactional(readOnly = true)
    public List<ProductoResponse> listarProductos(String q, Long categoriaId) {
        return productoRepo.buscarActivos(q, categoriaId).stream()
            .map(this::mapearProducto)
            .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerProducto(Long id) {
        Producto p = productoRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
        return mapearProducto(p);
    }

    @Transactional
    public ProductoResponse crearProducto(ProductoCreateRequest req) {
        Map<String, Object> atributos = req.atributos() != null ? req.atributos() : new HashMap<>();
        validarAtributosRequeridos(atributos);

        UnidadMedida unidadBase = unidadRepo.findById(req.unidadBaseId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidad base no encontrada"));

        Producto p = new Producto();
        p.setSku(req.sku().trim());
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion());
        p.setUnidadBase(unidadBase);
        p.setStockMinimo(req.stockMinimo() != null ? req.stockMinimo() : BigDecimal.ZERO);
        p.setAtributos(atributos);

        if (req.categoriaId() != null) {
            Categoria cat = categoriaRepo.findById(req.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
            p.setCategoria(cat);
        }

        boolean tieneDefault = req.presentaciones().stream().anyMatch(PresentacionRequest::esDefaultVenta);
        for (int i = 0; i < req.presentaciones().size(); i++) {
            PresentacionRequest pr = req.presentaciones().get(i);
            boolean esDefault = tieneDefault ? pr.esDefaultVenta() : (i == 0);
            p.getPresentaciones().add(construirPresentacion(p, pr, esDefault));
        }

        Producto guardado = productoRepo.save(p);
        return mapearProducto(guardado);
    }

    @Transactional
    public ProductoResponse actualizarProducto(Long id, ProductoUpdateRequest req) {
        Producto p = productoRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        Map<String, Object> atributos = req.atributos() != null ? req.atributos() : new HashMap<>();
        validarAtributosRequeridos(atributos);

        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion());
        p.setStockMinimo(req.stockMinimo() != null ? req.stockMinimo() : p.getStockMinimo());
        p.setAtributos(atributos);
        p.setActualizadoEn(OffsetDateTime.now());

        if (req.categoriaId() != null) {
            Categoria cat = categoriaRepo.findById(req.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
            p.setCategoria(cat);
        } else {
            p.setCategoria(null);
        }

        return mapearProducto(productoRepo.save(p));
    }

    @Transactional
    public void desactivarProducto(Long id) {
        Producto p = productoRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
        p.setActivo(false);
        p.setActualizadoEn(OffsetDateTime.now());
        productoRepo.save(p);
    }

    @Transactional
    public ProductoResponse agregarPresentacion(Long productoId, PresentacionRequest req) {
        Producto p = productoRepo.findByIdAndActivoTrue(productoId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        if (req.esDefaultVenta()) {
            p.getPresentaciones().forEach(existing -> existing.setEsDefaultVenta(false));
        }

        p.getPresentaciones().add(construirPresentacion(p, req, req.esDefaultVenta()));
        p.setActualizadoEn(OffsetDateTime.now());
        return mapearProducto(productoRepo.save(p));
    }

    // --- Búsqueda Rápida POS ---
    @Transactional(readOnly = true)
    public List<PosProductoItem> buscarParaPos(String q, Long listaPrecioId) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        String texto = q.trim();
        Long listaId = resolverListaPrecioId(listaPrecioId);

        // 1. Prioridad: coincidencia exacta por código de barras
        Optional<ProductoPresentacion> porBarras = presentacionRepo.findByCodigoBarrasAndActivoTrue(texto);
        if (porBarras.isPresent() && porBarras.get().getProducto().isActivo()) {
            return List.of(mapearPosItem(porBarras.get(), listaId));
        }

        // 2. Coincidencia parcial por SKU o nombre (máximo 20 productos)
        List<Producto> productos = productoRepo.buscarParaPos(texto, PageRequest.of(0, 20));
        List<PosProductoItem> resultados = new ArrayList<>();
        for (Producto prod : productos) {
            prod.getPresentaciones().stream()
                .filter(ProductoPresentacion::isActivo)
                .forEach(pres -> resultados.add(mapearPosItem(pres, listaId)));
        }
        return resultados;
    }

    // --- Helpers internos ---
    private void validarAtributosRequeridos(Map<String, Object> atributos) {
        List<DefinicionAtributo> requeridos = atributoRepo.findByActivoTrueAndRequeridoTrue();
        for (DefinicionAtributo def : requeridos) {
            Object valor = atributos.get(def.getCodigo());
            if (valor == null || valor.toString().isBlank()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El atributo requerido '" + def.getEtiqueta() + "' (" + def.getCodigo() + ") es obligatorio"
                );
            }
        }
    }

    private ProductoPresentacion construirPresentacion(Producto p, PresentacionRequest req, boolean esDefault) {
        UnidadMedida unidad = unidadRepo.findById(req.unidadMedidaId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidad de medida no encontrada"));

        ProductoPresentacion pres = new ProductoPresentacion();
        pres.setProducto(p);
        pres.setUnidadMedida(unidad);
        pres.setNombre(req.nombre().trim());
        pres.setCodigoBarras(req.codigoBarras() != null && !req.codigoBarras().isBlank() ? req.codigoBarras().trim() : null);
        pres.setFactorConversion(req.factorConversion());
        pres.setEsDefaultVenta(esDefault);

        if (req.precios() != null) {
            for (PrecioRequest pr : req.precios()) {
                ListaPrecio lista = listaPrecioRepo.findById(pr.listaPrecioId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lista de precios no encontrada"));
                PresentacionPrecio pp = new PresentacionPrecio();
                pp.setPresentacion(pres);
                pp.setListaPrecio(lista);
                pp.setPrecioFinal(pr.precioFinal());
                pres.getPrecios().add(pp);
            }
        }
        return pres;
    }

    private Long resolverListaPrecioId(Long listaPrecioId) {
        if (listaPrecioId != null) {
            return listaPrecioId;
        }
        return listaPrecioRepo.findFirstByEsDefaultTrueAndActivoTrue()
            .map(ListaPrecio::getId)
            .orElse(null);
    }

    private PosProductoItem mapearPosItem(ProductoPresentacion pres, Long listaPrecioId) {
        BigDecimal precio = pres.getPrecios().stream()
            .filter(pp -> listaPrecioId != null && pp.getListaPrecio().getId().equals(listaPrecioId))
            .map(PresentacionPrecio::getPrecioFinal)
            .findFirst()
            .orElseGet(() -> pres.getPrecios().stream()
                .map(PresentacionPrecio::getPrecioFinal)
                .findFirst()
                .orElse(BigDecimal.ZERO));

        return new PosProductoItem(
            pres.getProducto().getId(),
            pres.getProducto().getSku(),
            pres.getProducto().getNombre(),
            pres.getId(),
            pres.getNombre(),
            pres.getCodigoBarras(),
            pres.getFactorConversion(),
            precio
        );
    }

    private ProductoResponse mapearProducto(Producto p) {
        List<PresentacionResponse> presentaciones = p.getPresentaciones().stream()
            .filter(ProductoPresentacion::isActivo)
            .map(pres -> new PresentacionResponse(
                pres.getId(),
                pres.getUnidadMedida().getId(),
                pres.getUnidadMedida().getAbreviatura(),
                pres.getNombre(),
                pres.getCodigoBarras(),
                pres.getFactorConversion(),
                pres.isEsDefaultVenta(),
                pres.getPrecios().stream()
                    .map(pp -> new PrecioResponse(
                        pp.getId(),
                        pp.getListaPrecio().getId(),
                        pp.getListaPrecio().getNombre(),
                        pp.getPrecioFinal()
                    ))
                    .toList()
            ))
            .toList();

        return new ProductoResponse(
            p.getId(),
            p.getSku(),
            p.getNombre(),
            p.getDescripcion(),
            p.getCategoria() != null ? p.getCategoria().getId() : null,
            p.getCategoria() != null ? p.getCategoria().getNombre() : null,
            p.getUnidadBase().getId(),
            p.getUnidadBase().getAbreviatura(),
            p.getStockMinimo(),
            p.getCostoPromedio(),
            p.getAtributos(),
            presentaciones
        );
    }
}
