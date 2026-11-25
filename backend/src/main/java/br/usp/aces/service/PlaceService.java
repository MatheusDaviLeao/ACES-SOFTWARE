package br.usp.aces.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.usp.aces.dto.EstablishmentDetailsResponse;
import br.usp.aces.dto.EstablishmentImageResponse;
import br.usp.aces.dto.EstablishmentSummaryResponse;
import br.usp.aces.dto.CreateEstablishmentRequest;
import br.usp.aces.dto.ModerationReviewResponse;
import br.usp.aces.dto.OwnReviewResponse;
import br.usp.aces.dto.PerceptualAssessmentRequest;
import br.usp.aces.dto.PerceptualAssessmentResponse;
import br.usp.aces.dto.PerceptualSummaryResponse;
import br.usp.aces.dto.ReviewResponse;
import br.usp.aces.dto.UpsertReviewRequest;
import br.usp.aces.dto.UpdateManagedEstablishmentRequest;
import br.usp.aces.dto.UpdateEstablishmentDescriptionRequest;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.EstablishmentImage;
import br.usp.aces.model.PlaceReview;
import br.usp.aces.model.PerceptualAssessment;
import br.usp.aces.model.ReviewStatus;
import br.usp.aces.model.UserRole;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.EstablishmentImageRepository;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.PlaceReviewRepository;
import br.usp.aces.repository.PerceptualAssessmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PlaceService {
    private final EstablishmentRepository establishmentRepository;
    private final PlaceReviewRepository reviewRepository;
    private final PerceptualAssessmentRepository assessmentRepository;
    private final AppUserRepository userRepository;
    private final EstablishmentImageRepository imageRepository;
    private final DeviceRepository deviceRepository;

    public PlaceService(EstablishmentRepository establishmentRepository, PlaceReviewRepository reviewRepository,
            PerceptualAssessmentRepository assessmentRepository, AppUserRepository userRepository,
            EstablishmentImageRepository imageRepository, DeviceRepository deviceRepository) {
        this.establishmentRepository = establishmentRepository;
        this.reviewRepository = reviewRepository;
        this.assessmentRepository = assessmentRepository;
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.deviceRepository = deviceRepository;
    }

    @Transactional(readOnly = true)
    public List<EstablishmentSummaryResponse> listEstablishments() {
        return establishmentRepository.findBySimulationEnvironmentFalse().stream()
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

    @Transactional
    public EstablishmentSummaryResponse updateEstablishmentDescription(long establishmentId,
            UpdateEstablishmentDescriptionRequest request) {
        Establishment establishment = requireEstablishment(establishmentId);
        establishment.updateDescription(normalizeOptional(request.description()));
        return toSummary(establishmentRepository.save(establishment));
    }

    @Transactional
    public void deleteEstablishment(long establishmentId) {
        Establishment establishment = requireEstablishment(establishmentId);
        if (deviceRepository.existsByEstablishmentId(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível remover um local que possui dispositivos vinculados.");
        }
        if (reviewRepository.existsByEstablishmentId(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível remover um local que possui avaliações registradas.");
        }
        if (userRepository.existsByManagedEstablishmentId(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Remova ou transfira a conta gerente vinculada antes de remover este local.");
        }
        establishmentRepository.delete(establishment);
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
                summary.category(), summary.averageRating(), summary.reviewCount(), summary.images(), perceptualSummary, reviews);
    }

    @Transactional(readOnly = true)
    public EstablishmentDetailsResponse getManagedEstablishment(long managerId) {
        return getEstablishment(requireManagedEstablishment(managerId).getId());
    }

    @Transactional
    public EstablishmentDetailsResponse updateManagedDescription(long managerId, UpdateManagedEstablishmentRequest request) {
        Establishment establishment = requireManagedEstablishment(managerId);
        establishment.updateDescription(normalizeOptional(request.description()));
        establishmentRepository.save(establishment);
        return getEstablishment(establishment.getId());
    }

    @Transactional
    public EstablishmentImageResponse addManagedImage(long managerId, MultipartFile image) {
        Establishment establishment = requireManagedEstablishment(managerId);
        return addImage(establishment, image);
    }

    @Transactional
    public EstablishmentImageResponse addEstablishmentImage(long establishmentId, MultipartFile image) {
        return addImage(requireEstablishment(establishmentId), image);
    }

    private EstablishmentImageResponse addImage(Establishment establishment, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione uma imagem para enviar.");
        }
        if (image.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A imagem deve ter no máximo 10 MB.");
        }
        String contentType = image.getContentType();
        if (!List.of("image/jpeg", "image/png", "image/webp").contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie uma imagem JPEG, PNG ou WebP.");
        }
        if (imageRepository.countByEstablishmentId(establishment.getId()) >= 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este local já possui o máximo de 8 imagens.");
        }
        try {
            EstablishmentImage saved = imageRepository.save(new EstablishmentImage(establishment, contentType, image.getBytes()));
            return toImageResponse(saved);
        } catch (java.io.IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível ler a imagem enviada.");
        }
    }

    @Transactional
    public void removeManagedImage(long managerId, long imageId) {
        Establishment establishment = requireManagedEstablishment(managerId);
        EstablishmentImage image = imageRepository.findByIdAndEstablishmentId(imageId, establishment.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagem não encontrada."));
        imageRepository.delete(image);
    }

    @Transactional
    public void removeEstablishmentImage(long establishmentId, long imageId) {
        requireEstablishment(establishmentId);
        EstablishmentImage image = imageRepository.findByIdAndEstablishmentId(imageId, establishmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagem não encontrada."));
        imageRepository.delete(image);
    }

    @Transactional(readOnly = true)
    public EstablishmentImage getImage(long establishmentId, long imageId) {
        return imageRepository.findByIdAndEstablishmentId(imageId, establishmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagem não encontrada."));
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
    public List<ModerationReviewResponse> listReviewsForModeration(Long establishmentId, Integer rating, String authorQuery,
            ReviewStatus status) {
        String normalizedAuthor = normalizeOptional(authorQuery);
        Specification<PlaceReview> filters = (root, query, builder) -> builder.conjunction();
        filters = filters.and((root, query, builder) -> builder.equal(root.get("status"), status));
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
        if (status == ReviewStatus.HIDDEN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use apenas os estados publicada ou removida.");
        }
        PlaceReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Avaliação não encontrada."));
        review.changeStatus(status);
        return toModerationResponse(reviewRepository.save(review));
    }

    private EstablishmentSummaryResponse toSummary(Establishment establishment) {
        List<PlaceReview> reviews = reviewRepository.findByEstablishmentIdAndStatus(establishment.getId(), ReviewStatus.PUBLISHED);
        Double average = reviews.isEmpty() ? null : reviews.stream().mapToInt(PlaceReview::getRating).average().orElseThrow();
        List<EstablishmentImageResponse> images = imageRepository.findByEstablishmentIdOrderByIdAsc(establishment.getId()).stream()
                .map(this::toImageResponse).toList();
        return new EstablishmentSummaryResponse(establishment.getId(), establishment.getName(), establishment.getDescription(),
                establishment.getAddress(), establishment.getCategory(), average, reviews.size(), images);
    }

    private Establishment requireEstablishment(long establishmentId) {
        return establishmentRepository.findById(establishmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado."));
    }

    private Establishment requireManagedEstablishment(long managerId) {
        AppUser manager = userRepository.findById(managerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não encontrado."));
        if (manager.getRole() != UserRole.ESTABLISHMENT_MANAGER || manager.getManagedEstablishment() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta conta não gerencia um estabelecimento.");
        }
        return manager.getManagedEstablishment();
    }

    private EstablishmentImageResponse toImageResponse(EstablishmentImage image) {
        return new EstablishmentImageResponse(image.getId());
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
