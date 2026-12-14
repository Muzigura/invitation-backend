package com.Invitation.demo.graphql;

import com.Invitation.demo.entities.*;
import com.Invitation.demo.enums.TemplateStatus;
import com.Invitation.demo.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryRepository categories;
    private final TemplateRepository templates;
    private final EnvelopeRepository envelopes;

    @QueryMapping
    public List<Category> categories() {
        return categories.findByParentIsNullOrderBySortOrderAsc();
    }

    @QueryMapping
    public List<Template> templates(@Argument String categorySlug,
                                    @Argument int page, @Argument int size) {
        var pageable = PageRequest.of(page, Math.min(size, 50));
        var result = (categorySlug == null || categorySlug.isBlank())
                ? templates.findByStatus(TemplateStatus.PUBLISHED, pageable)
                : templates.findByCategorySlugAndStatus(categorySlug, TemplateStatus.PUBLISHED, pageable);
        return result.getContent();
    }

    @QueryMapping
    public Template template(@Argument String slug) {
        return templates.findBySlug(slug).orElse(null);
    }

    @QueryMapping
    public List<Envelope> envelopes() {
        return envelopes.findAll();
    }
}
