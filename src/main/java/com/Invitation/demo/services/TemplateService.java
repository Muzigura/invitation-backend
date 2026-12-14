package com.Invitation.demo.services;

import com.Invitation.demo.entities.Category;
import com.Invitation.demo.entities.Template;
import com.Invitation.demo.enums.TemplateStatus;
import com.Invitation.demo.repository.CategoryRepository;
import com.Invitation.demo.repository.InvitationRepository;
import com.Invitation.demo.repository.OrderRepository;
import com.Invitation.demo.repository.TemplateRepository;
import com.Invitation.demo.requests.TemplateRequest;
import com.Invitation.demo.responses.TemplateResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private static final int MAX_DESIGN_CHARS = 500_000;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;
    private static final BigDecimal MAX_PRICE = new BigDecimal("1000");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final TemplateRepository templateRepository;
    private final CategoryRepository categoryRepository;
    private final InvitationRepository invitationRepository;
    private final OrderRepository orderRepository;

    // admin view: any status, full design
    @Transactional(readOnly = true)
    public TemplateResponse show(Long id) {
        return toResponse(findActive(id), false);
    }

    // public view: published only, premium designs hidden
    @Transactional(readOnly = true)
    public TemplateResponse findBySlug(String slug) {
        return templateRepository.findBySlugAndStatusAndDeletedAtIsNull(slug, TemplateStatus.PUBLISHED)
                .map(t -> toResponse(t, true))
                .orElseThrow(() -> new EntityNotFoundException("Template not found: " + slug));
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> index(TemplateStatus status) {
        List<Template> templates = status == null
                ? templateRepository.findByDeletedAtIsNullOrderByCreatedAtDesc()
                : templateRepository.findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status);
        return templates.stream().map(t -> toResponse(t, false)).toList();
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> published(String categorySlug, Boolean premium, Integer page, Integer size) {
        int p = page != null ? Math.max(0, page) : 0;
        int s = size != null ? Math.min(Math.max(1, size), MAX_PAGE_SIZE) : DEFAULT_PAGE_SIZE;

        return templateRepository.searchPublished(
                        TemplateStatus.PUBLISHED,
                        clean(categorySlug),
                        premium,
                        PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream()
                .map(t -> toResponse(t, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> deleted() {
        return templateRepository.findByDeletedAtIsNotNullOrderByCreatedAtDesc()
                .stream().map(t -> toResponse(t, false)).toList();
    }

    @Transactional
    public TemplateResponse store(TemplateRequest request) {
        if (isBlank(request.getTitle())) {
            throw new IllegalArgumentException("Template title is required");
        }
        if (request.getCategoryId() == null) {
            throw new IllegalArgumentException("categoryId is required");
        }
        Category category = findActiveCategory(request.getCategoryId());

        String slug = isBlank(request.getSlug()) ? slugify(request.getTitle()) : slugify(request.getSlug());
        // the DB unique key on slug also covers soft-deleted rows
        if (templateRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Slug already exists: " + slug);
        }

        boolean premium = Boolean.TRUE.equals(request.getPremium());

        Template template = Template.builder()
                .title(request.getTitle().trim())
                .slug(slug)
                .category(category)
                .previewUrl(clean(request.getPreviewUrl()))
                .premium(premium)
                .price(normalizePrice(premium, request.getPrice()))
                .designJson(cleanDesign(request.getDesignJson()))
                .build();                                  // status defaults to DRAFT

        return toResponse(templateRepository.save(template), false);
    }

    @Transactional
    public TemplateResponse update(Long id, TemplateRequest request) {
        Template template = findActive(id);

        if (request.getTitle() != null) {
            if (request.getTitle().isBlank()) {
                throw new IllegalArgumentException("Template title cannot be empty");
            }
            template.setTitle(request.getTitle().trim());
        }
        if (!isBlank(request.getSlug())) {
            String slug = slugify(request.getSlug());
            if (templateRepository.existsBySlugAndIdNot(slug, id)) {
                throw new IllegalArgumentException("Slug already exists: " + slug);
            }
            template.setSlug(slug);
        }
        if (request.getCategoryId() != null) {
            template.setCategory(findActiveCategory(request.getCategoryId()));
        }
        // null = unchanged, blank = clear the field
        if (request.getPreviewUrl() != null) template.setPreviewUrl(clean(request.getPreviewUrl()));
        if (request.getDesignJson() != null) template.setDesignJson(cleanDesign(request.getDesignJson()));

        // premium and price are checked together, as they will be after this update
        boolean premium = request.getPremium() != null ? request.getPremium() : template.isPremium();
        BigDecimal price = request.getPrice() != null ? request.getPrice() : template.getPrice();
        template.setPremium(premium);
        template.setPrice(normalizePrice(premium, price));

        return toResponse(templateRepository.save(template), false);
    }

    @Transactional
    public void publish(Long id) {
        Template template = findActive(id);
        if (template.getStatus() == TemplateStatus.PUBLISHED) {
            throw new IllegalStateException("Template is already published");
        }
        if (template.getDesignJson() == null || template.getDesignJson().isEmpty()) {
            throw new IllegalArgumentException("Add a design before publishing");
        }
        if (isBlank(template.getPreviewUrl())) {
            throw new IllegalArgumentException("Add a preview image before publishing");
        }
        if (template.getCategory().getDeletedAt() != null) {
            throw new IllegalArgumentException("The template's category is deleted");
        }
        template.setStatus(TemplateStatus.PUBLISHED);
        templateRepository.save(template);
    }

    @Transactional
    public void archive(Long id) {
        Template template = findActive(id);
        if (template.getStatus() == TemplateStatus.ARCHIVED) {
            throw new IllegalStateException("Template is already archived");
        }
        template.setStatus(TemplateStatus.ARCHIVED);
        templateRepository.save(template);
    }

    @Transactional
    public void softDelete(Long id) {
        Template template = findActive(id);
        template.softDelete();
        templateRepository.save(template);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Template template = templateRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Template not found: " + id));
        if (template.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the template first");
        }
        if (invitationRepository.existsByTemplateId(id)) {
            throw new IllegalStateException("Template is used by existing invitations");
        }
        if (orderRepository.existsByTemplateId(id)) {
            throw new IllegalStateException("Template has orders and must be kept for the payment history");
        }
        templateRepository.delete(template);
    }

    @Transactional
    public void restore(Long id) {
        Template template = templateRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Template not found: " + id));
        if (template.getDeletedAt() == null) {
            throw new IllegalStateException("Template is not deleted");
        }
        if (template.getCategory().getDeletedAt() != null) {
            throw new IllegalStateException("Restore the category first");
        }
        template.setDeletedAt(null);
        templateRepository.save(template);
    }

    // ---------- helpers ----------

    private Template findActive(Long id) {
        return templateRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Template not found: " + id));
    }

    private Category findActiveCategory(Long id) {
        return categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + id));
    }

    // free templates never carry a price; premium ones need one
    private BigDecimal normalizePrice(boolean premium, BigDecimal price) {
        if (!premium) return null;
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("A premium template needs a price greater than 0");
        }
        if (price.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Price cannot be more than " + MAX_PRICE);
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    // checks the size and returns a clean copy
    private Map<String, Object> cleanDesign(Map<String, Object> design) {
        if (design == null) return null;
        try {
            String json = MAPPER.writeValueAsString(design);
            if (json.length() > MAX_DESIGN_CHARS) {
                throw new IllegalArgumentException("Design is too large (max " + MAX_DESIGN_CHARS + " characters)");
            }
            return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid design JSON");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // trims; blank becomes null
    private String clean(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private String slugify(String text) {
        String s = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (s.isEmpty()) throw new IllegalArgumentException("Invalid slug");
        return s;
    }

    // forPublic = true hides the design of premium templates; invitations copy it on the server after payment
    private TemplateResponse toResponse(Template t, boolean forPublic) {
        Category c = t.getCategory();
        boolean hideDesign = forPublic && t.isPremium();

        return TemplateResponse.builder()
                .id(t.getId())
                .title(t.getTitle())
                .slug(t.getSlug())
                .categoryId(c.getId())
                .categoryName(c.getName())
                .categorySlug(c.getSlug())
                .previewUrl(t.getPreviewUrl())
                .premium(t.isPremium())
                .price(t.getPrice())
                .status(t.getStatus())
                .designJson(hideDesign ? null : t.getDesignJson())
                .createdAt(t.getCreatedAt())
                .deletedAt(t.getDeletedAt())
                .build();
    }
}