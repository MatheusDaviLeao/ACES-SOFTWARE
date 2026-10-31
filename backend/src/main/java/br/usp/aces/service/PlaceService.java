package br.usp.aces.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.usp.aces.dto.EstablishmentDetailsResponse;
import br.usp.aces.dto.EstablishmentSummaryResponse;
import br.usp.aces.dto.CreateEstablishmentRequest;
import br.usp.aces.dto.ModerationReviewResponse;
import br.usp.aces.dto.OwnReviewResponse;
import br.usp.aces.dto.PerceptualAssessmentRequest;
import br.usp.aces.dto.PerceptualAssessmentResponse;
import br.usp.aces.dto.PerceptualSummaryResponse;
import br.usp.aces.dto.ReviewResponse;
import br.usp.aces.dto.UpsertReviewRequest;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.PlaceReview;
import br.usp.aces.model.PerceptualAssessment;
import br.usp.aces.model.ReviewStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.PlaceReviewRepository;
import br.usp.aces.repository.PerceptualAssessmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlaceService {
    private final EstablishmentRepository establishmentRepository;
    private final PlaceReviewRepository reviewRepository;
    private final PerceptualAssessmentRepository assessmentRepository;
    private final AppUserRepository userRepository;

    public PlaceService(EstablishmentRepository establishmentRepository, PlaceReviewRepository reviewRepository,
            PerceptualAssessmentRepository assessmentRepository, AppUserRepository userRepository) {
        this.establishmentRepository = establishmentRepository;
        this.reviewRepository = reviewRepository;
        this.assessmentRepository = assessmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<EstablishmentSummaryResponse> listEstablishments() {
        return establishmentRepository.findAll().stream()
                .map(this::toSummary)
                .sorted(Comparator.comparing(EstablishmentSummaryResponse::averageRating,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(EstablishmentSummaryResponse::reviewCount, Comparator.reverseOrder())
                        .thenComparing(EstablishmentSummaryResponse::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional
    public EstablishmentSummaryResponse createEstablishment(CreateEstablishmentRequest request) {
        String name = request.name().trim();
        if (establishmentRepository.findFirstByName(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um local com este nome.");
        }
        Establishment establishment = establishmentRepository.save(new Establishment(name,
                normalizeOptional(request.description()), normalizeOptional(request.address()), normalizeOptional(request.category())));
        return toSummary(establishment);
    }

    @Transactional(readOnly = true)
    public EstablishmentDetailsResponse getEstablishment(long establishmentId) {
        Establishment establishment = requireEstablishment(establishmentId);
        EstablishmentSummaryResponse summary = toSummary(establishment);
        List<ReviewResponse> reviews = reviewRepository
                .findByEstablishmentIdAndStatusOrderByCreatedAtDesc(establishmentId, ReviewStatus.PUBLISHED)
                .stream().map(this::toReviewResponse).toList();
        PerceptualSummaryResponse perceptualSummary = PerceptualSummaryFactory.summarize(
                assessmentRepository.findPublicByEstablishmentId(establishmentId, ReviewStatus.PUBLISHED));
        return new EstablishmentDetailsResponse(summary.id(), summary.name(), summary.description(), summary.address(),
                summary.category(), summary.averageRating(), summary.reviewCount(), perceptualSummary, reviews);
    }

    @Transactional
    public ReviewResponse upsertReview(long establishmentId, long authorId, UpsertReviewRequest request) {
        Establishment establishment = requireEstablishment(establishmentId);
        AppUser author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não encontrado."));
        String comment = normalizeComment(request.comment());
        PlaceReview review = reviewRepository.findByEstablishmentIdAndAuthorId(establishmentId, authorId)
                .map(existing -> {
                    existing.update(request.rating(), comment);
                    return existing;
                })
                .orElseGet(() -> new PlaceReview(establishment, author, request.rating(), comment));
        review = reviewRepository.save(review);
        if (Boolean.TRUE.equals(request.removePerception()) && request.perception() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Não é possível enviar e remover o questionário perceptivo na mesma avaliação.");
        }
        if (Boolean.TRUE.equals(request.removePerception())) {
            assessmentRepository.findByReviewId(review.getId()).ifPresent(assessmentRepository::delete);
        }
        if (request.perception() != null) upsertPerception(review, request.perception());
        return toReviewResponse(review);
    }

    @Transactional(readOnly = true)
    public OwnReviewResponse getOwnReview(long establishmentId, long authorId) {
        return reviewRepository.findByEstablishmentIdAndAuthorId(establishmentId, authorId).map(review -> {
            PerceptualAssessmentResponse perception = assessmentRepository.findByReviewId(review.getId())
                    .map(this::toPerceptualResponse).orElse(null);
            return new OwnReviewResponse(review.getRating(), review.getComment(), perception);
        }).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<ModerationReviewResponse> listReviewsForModeration(Long establishmentId, Integer rating, String authorQuery) {
        String normalizedAuthor = normalizeOptional(authorQuery);
        Specification<PlaceReview> filters = (root, query, builder) -> builder.conjunction();
        if (establishmentId != null) {
            filters = filters.and((root, query, builder) -> builder.equal(root.get("establishment").get("id"), establishmentId));
        }
        if (rating != null) {
            filters = filters.and((root, query, builder) -> builder.equal(root.get("rating"), rating));
        }
        if (normalizedAuthor != null) {
            String pattern = "%" + normalizedAuthor.toLowerCase(Locale.ROOT) + "%";
            filters = filters.and((root, query, builder) -> builder.or(
                    builder.like(builder.lower(root.get("author").get("displayName")), pattern),
                    builder.like(builder.lower(root.get("author").get("email")), pattern)));
        }
        return reviewRepository.findAll(filters, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(this::toModerationResponse).toList();
    }

    @Transactional
    public ModerationReviewResponse moderateReview(long reviewId, ReviewStatus status) {
        PlaceReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Avaliação não encontrada."));
        review.changeStatus(status);
        return toModerationResponse(reviewRepository.save(review));
    }

    private EstablishmentSummaryResponse toSummary(Establishment establishment) {
        List<PlaceReview> reviews = reviewRepository.findByEstablishmentIdAndStatus(establishment.getId(), ReviewStatus.PUBLISHED);
        Double average = reviews.isEmpty() ? null : reviews.stream().mapToInt(PlaceReview::getRating).average().orElseThrow();
        return new EstablishmentSummaryResponse(establishment.getId(), establishment.getName(), establishment.getDescription(),
                establishment.getAddress(), establishment.getCategory(), average, reviews.size());
    }

    private Establishment requireEstablishment(long establishmentId) {
        return establishmentRepository.findById(establishmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado."));
    }

    private ReviewResponse toReviewResponse(PlaceReview review) {
        return new ReviewResponse(review.getId(), review.getRating(), review.getComment(), review.getAuthor().getDisplayName(),
                review.getCreatedAt(), review.getUpdatedAt(), review.getStatus());
    }

    private ModerationReviewResponse toModerationResponse(PlaceReview review) {
        return new ModerationReviewResponse(review.getId(), review.getEstablishment().getId(), review.getEstablishment().getName(),
                review.getAuthor().getId(), review.getAuthor().getDisplayName(), review.getAuthor().getEmail(), review.getRating(),
                review.getComment(), review.getStatus(), review.getCreatedAt(), review.getUpdatedAt());
    }

    private void upsertPerception(PlaceReview review, PerceptualAssessmentRequest request) {
        requireCompletePerception(request);
        boolean researchConsent = Boolean.TRUE.equals(request.researchConsent());
        PerceptualAssessment assessment = assessmentRepository.findByReviewId(review.getId())
                .orElseGet(() -> new PerceptualAssessment(review, request.intensityComfortRating(),
                        request.soundPredictabilityRating(), request.repetitiveSoundComfortRating(),
                        request.conversationEaseRating(), request.visitDate(), researchConsent));
        if (assessment.getId() != null) {
            assessment.update(request.intensityComfortRating(), request.soundPredictabilityRating(),
                    request.repetitiveSoundComfortRating(), request.conversationEaseRating(), request.visitDate(), researchConsent);
        }
        assessmentRepository.save(assessment);
    }

    private void requireCompletePerception(PerceptualAssessmentRequest request) {
        if (request.intensityComfortRating() == null || request.soundPredictabilityRating() == null
                || request.repetitiveSoundComfortRating() == null || request.conversationEaseRating() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Responda às quatro dimensões perceptivas ou remova o questionário da avaliação.");
        }
    }

    private PerceptualAssessmentResponse toPerceptualResponse(PerceptualAssessment assessment) {
        return new PerceptualAssessmentResponse(assessment.getQuestionnaireVersion(), assessment.getIntensityComfortRating(),
                assessment.getSoundPredictabilityRating(), assessment.getRepetitiveSoundComfortRating(),
                assessment.getConversationEaseRating(), assessment.getVisitDate(), assessment.getResearchConsentAt() != null);
    }

    private String normalizeComment(String comment) {
        if (comment == null || comment.isBlank()) return null;
        return comment.trim();
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
