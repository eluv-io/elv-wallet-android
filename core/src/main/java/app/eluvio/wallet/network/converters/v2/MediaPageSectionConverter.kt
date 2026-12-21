package app.eluvio.wallet.network.converters.v2

import app.eluvio.wallet.data.entities.v2.HeroActionEntity
import app.eluvio.wallet.data.entities.v2.MediaPageSectionEntity
import app.eluvio.wallet.data.entities.v2.SectionItemEntity
import app.eluvio.wallet.data.entities.v2.display.DisplaySettingsEntity
import app.eluvio.wallet.network.converters.v2.permissions.toContentPermissionsEntity
import app.eluvio.wallet.network.dto.v2.HeroActionDto
import app.eluvio.wallet.network.dto.v2.HeroItemDto
import app.eluvio.wallet.network.dto.v2.MediaPageSectionDto
import app.eluvio.wallet.network.dto.v2.SectionItemDto
import app.eluvio.wallet.util.realm.toRealmListOrEmpty

private const val TYPE_PROPERTY_LINK = "property_link"
private const val TYPE_SUBPROPERTY_LINK = "subproperty_link"
private const val TYPE_PAGE_LINK = "page_link"
private const val TYPE_EXTERNAL_LINK = "external_link"
private const val TYPE_SEARCH_PAGE_LINK = "search_page_link"

private val supportedSectionItemTypes =
    setOf(
        "media",
        "item_purchase",
        "visual_only",
        TYPE_PROPERTY_LINK,
        TYPE_SUBPROPERTY_LINK,
        TYPE_PAGE_LINK,
        TYPE_EXTERNAL_LINK,
        TYPE_SEARCH_PAGE_LINK,
    )

fun MediaPageSectionDto.toEntity(baseUrl: String): MediaPageSectionEntity {
    val dto = this

    return MediaPageSectionEntity().apply {
        id = dto.id
        type = dto.type
        displaySettings = dto.display?.toEntity(baseUrl) ?: DisplaySettingsEntity()
        if (type == MediaPageSectionEntity.TYPE_HERO) {
            items = dto.heroItems?.map { it.toEntity(baseUrl) }.toRealmListOrEmpty()
            // Find some non-null bg image/video from children and apply to self
            items.forEach { sectionItem ->
                sectionItem.displaySettings?.heroBackgroundImageUrl?.let {
                    displaySettings?.heroBackgroundImageUrl = it
                }
                sectionItem.displaySettings?.heroBackgroundVideoHash?.let {
                    displaySettings?.heroBackgroundVideoHash = it
                }
            }
        } else {
            items = dto.content?.mapNotNull { it.toEntity(baseUrl) }.toRealmListOrEmpty()
        }

        dto.filters
            // A lone "All" tab isn't worth showing.
            ?.takeIf { filters ->
                !filters.primaryFilter.isNullOrEmpty() &&
                    filters.filterOptions.orEmpty().any { it.primaryFilterValue.isNotEmpty() }
            }
            ?.let { filters ->
                primaryFilter = filters.primaryFilter
                primaryFilterOptions =
                    filters.filterOptions?.map { it.toEntity(baseUrl) }.toRealmListOrEmpty()
                primaryFilterStyle = filters.primaryFilterStyle?.ifEmpty { null }
                showPrimaryFilterInPageView = filters.showPrimaryFilterInPageView == true
            }
        secondaryFilter = dto.secondaryFilter

        rawPermissions = dto.permissions?.toContentPermissionsEntity()

        visibility = dto.visibility?.ifEmpty { null }

        subSections = dto.subSections?.map { it.toEntity(baseUrl) }.toRealmListOrEmpty()
    }
}

private fun SectionItemDto.toEntity(baseUrl: String): SectionItemEntity? {
    val dto = this
    if (dto.type !in supportedSectionItemTypes) return null
    return SectionItemEntity().apply {
        id = dto.id
        mediaType = dto.mediaType
        // Add the sectionItem id as a prefix to prevent conflicts when pulling media items from DB
        // and multiple section items point to the same media. This causes issues in permission
        // resolution. We don't need to prefix SectionItems with Section ids because they are
        // unique, and there's no way to have 2 sections point to the same sectionItem.
        media = dto.media?.toEntity(baseUrl, parentPrefix = "${dto.id}_")
        if (dto.type == "media" && media == null) {
            // This section is supposed to be a media item, but the media is missing. Ignore.
            return null
        }
        useMediaDisplaySettings = dto.useMediaSettings == true
        rawPermissions = dto.permissions?.toContentPermissionsEntity()

        linkData = dto.getLinkDataEntity()

        bannerImageUrl = dto.bannerImage?.toUrl(baseUrl)

        isPurchaseItem = dto.type == "item_purchase"

        isSearchPageLink = dto.type == TYPE_SEARCH_PAGE_LINK
        if (isSearchPageLink) {
            // Like the link fields, these are only meaningful for this item type.
            searchPrimaryFilter = dto.primaryFilter?.ifEmpty { null }
            searchSecondaryFilter = dto.secondaryFilter?.ifEmpty { null }
        }

        displaySettings = dto.display?.toEntity(baseUrl)

        disabled = dto.disabled == true
    }
}

private fun HeroItemDto.toEntity(baseUrl: String): SectionItemEntity {
    val dto = this
    return SectionItemEntity().apply {
        id = dto.id
        displaySettings = dto.display?.toEntity(baseUrl)
        actions = dto.actions?.mapNotNull { it.toEntity() }.toRealmListOrEmpty()
    }
}

private fun HeroActionDto.toEntity(): HeroActionEntity? {
    val dto = this
    if (dto.hideOnTv == true) return null
    if (dto.behavior !in HeroActionEntity.supportedBehaviors) return null
    return HeroActionEntity().apply {
        id = dto.id
        behavior = dto.behavior
        // Like SectionItems, the server doesn't clear the link fields that don't apply to the
        // current behavior, so only read the one that does.
        when (dto.behavior) {
            HeroActionEntity.BEHAVIOR_MEDIA_LINK -> mediaId = dto.mediaId?.ifEmpty { null }
            HeroActionEntity.BEHAVIOR_PAGE_LINK -> pageId = dto.pageId?.ifEmpty { null }
            HeroActionEntity.BEHAVIOR_EXTERNAL_LINK -> url = dto.url?.ifEmpty { null }
            HeroActionEntity.BEHAVIOR_PROPERTY_LINK -> {
                propertyId = dto.property?.ifEmpty { null }
                pageId = dto.propertyPage?.ifEmpty { null }
            }

            HeroActionEntity.BEHAVIOR_SUBPROPERTY_LINK -> {
                propertyId = dto.subproperty?.ifEmpty { null }
                pageId = dto.subpropertyPage?.ifEmpty { null }
            }
        }
        text = dto.button?.text?.ifEmpty { null }
        visibility = dto.visibility?.ifEmpty { null }
        permissions = dto.permissions.toRealmListOrEmpty()
        backgroundColor = dto.button?.backgroundColor?.ifEmpty { null }
        textColor = dto.button?.textColor?.ifEmpty { null }
        borderColor = dto.button?.borderColor?.ifEmpty { null }
        borderRadius = dto.button?.borderRadius
    }
}

/**
 * Returns a [SectionItemEntity.LinkData] object if this SectionItem represents a link.
 * Because the server doesn't clear irrelevant fields, we can't just find the first non-null link
 * field. We have to only look at the fields for the corresponding type.
 */
private fun SectionItemDto.getLinkDataEntity(): SectionItemEntity.LinkData? {
    return when (type) {
        TYPE_PROPERTY_LINK -> {
            SectionItemEntity.LinkData().apply {
                linkPropertyId = propertyId
                linkPageId = propertyPageId
            }
        }

        TYPE_SUBPROPERTY_LINK -> {
            SectionItemEntity.LinkData().apply {
                linkPropertyId = subpropertyId
                linkPageId = subpropertyPageId
            }
        }

        TYPE_PAGE_LINK -> {
            SectionItemEntity.LinkData().apply {
                linkPageId = pageId
            }
        }

        TYPE_EXTERNAL_LINK -> {
            SectionItemEntity.LinkData().apply {
                externalLink = url
            }
        }

        else -> null
    }
}
