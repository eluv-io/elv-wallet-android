package app.eluvio.wallet.data.entities.v2.display

import app.eluvio.wallet.data.entities.FabricUrlEntity
import app.eluvio.wallet.data.entities.v2.CardSize
import app.eluvio.wallet.data.entities.v2.DisplayFormat
import app.eluvio.wallet.data.entities.v2.TextJustification
import app.eluvio.wallet.util.realm.realmEnum
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.xilinjia.krdb.ext.realmListOf
import io.github.xilinjia.krdb.types.EmbeddedRealmObject
import io.github.xilinjia.krdb.types.TypedRealmObject
import io.github.xilinjia.krdb.types.annotations.Ignore
import kotlin.reflect.KClass

class DisplaySettingsEntity : EmbeddedRealmObject, DisplaySettings {
    override var title: String? = null
    override var subtitle: String? = null
    override var headers = realmListOf<String>()
    override var description: String? = null
    override var descriptionRichText: String? = null

    override var forcedAspectRatio: Float? = null
    override var thumbnailLandscapeUrl: FabricUrlEntity? = null
    override var thumbnailPortraitUrl: FabricUrlEntity? = null
    override var thumbnailSquareUrl: FabricUrlEntity? = null

    override var displayLimit: Int? = null
    override var displayLimitType: String? = null

    @Ignore
    override var displayFormat: DisplayFormat by realmEnum(::_displayFormat)
    private var _displayFormat: String = DisplayFormat.UNKNOWN.value

    @Ignore
    override var cardSize: CardSize by realmEnum(::_cardSize)
    private var _cardSize: String = CardSize.MEDIUM.value

    override var logoUrl: FabricUrlEntity? = null
    override var logoText: String? = null
    override var titleIconUrl: FabricUrlEntity? = null
    override var inlineBackgroundColor: String? = null
    override var inlineBackgroundImageUrl: FabricUrlEntity? = null

    override var heroBackgroundImageUrl: FabricUrlEntity? = null
    override var heroBackgroundVideoHash: String? = null

    override var hiddenOnTv: Boolean? = null

    override var fullBleed: Boolean? = null

    override var cardThemeId: String? = null

    override var showItemTitles: Boolean? = null

    @Ignore
    override var textJustification: TextJustification by realmEnum(::_textJustification)
    private var _textJustification: String = TextJustification.LEFT.value

    @Ignore
    override var justification: TextJustification by realmEnum(::_justification)
    private var _justification: String = TextJustification.LEFT.value

    override fun toString(): String {
        return "DisplaySettingsEntity(title=$title, subtitle=$subtitle, headers=$headers, description=$description, descriptionRichText=$descriptionRichText, forcedAspectRatio=$forcedAspectRatio, thumbnailLandscapeUrl=$thumbnailLandscapeUrl, thumbnailPortraitUrl=$thumbnailPortraitUrl, thumbnailSquareUrl=$thumbnailSquareUrl, displayLimit=$displayLimit, displayLimitType=$displayLimitType, _displayFormat='$_displayFormat', _cardSize='$_cardSize', logoUrl=$logoUrl, logoText=$logoText, titleIconUrl=$titleIconUrl, inlineBackgroundColor=$inlineBackgroundColor, inlineBackgroundImageUrl=$inlineBackgroundImageUrl, heroBackgroundImageUrl=$heroBackgroundImageUrl, heroBackgroundVideoHash=$heroBackgroundVideoHash, hiddenOnTv=$hiddenOnTv, fullBleed=$fullBleed, cardThemeId=$cardThemeId, showItemTitles=$showItemTitles, _textJustification='$_textJustification', _justification='$_justification')"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as DisplaySettingsEntity

        if (title != other.title) return false
        if (subtitle != other.subtitle) return false
        if (headers != other.headers) return false
        if (description != other.description) return false
        if (descriptionRichText != other.descriptionRichText) return false
        if (forcedAspectRatio != other.forcedAspectRatio) return false
        if (thumbnailLandscapeUrl != other.thumbnailLandscapeUrl) return false
        if (thumbnailPortraitUrl != other.thumbnailPortraitUrl) return false
        if (thumbnailSquareUrl != other.thumbnailSquareUrl) return false
        if (displayLimit != other.displayLimit) return false
        if (displayLimitType != other.displayLimitType) return false
        if (_displayFormat != other._displayFormat) return false
        if (_cardSize != other._cardSize) return false
        if (logoUrl != other.logoUrl) return false
        if (logoText != other.logoText) return false
        if (titleIconUrl != other.titleIconUrl) return false
        if (inlineBackgroundColor != other.inlineBackgroundColor) return false
        if (inlineBackgroundImageUrl != other.inlineBackgroundImageUrl) return false
        if (heroBackgroundImageUrl != other.heroBackgroundImageUrl) return false
        if (heroBackgroundVideoHash != other.heroBackgroundVideoHash) return false
        if (hiddenOnTv != other.hiddenOnTv) return false
        if (fullBleed != other.fullBleed) return false
        if (cardThemeId != other.cardThemeId) return false
        if (showItemTitles != other.showItemTitles) return false
        if (_textJustification != other._textJustification) return false
        if (_justification != other._justification) return false

        return true
    }

    override fun hashCode(): Int {
        var result = title?.hashCode() ?: 0
        result = 31 * result + (subtitle?.hashCode() ?: 0)
        result = 31 * result + headers.hashCode()
        result = 31 * result + (description?.hashCode() ?: 0)
        result = 31 * result + (descriptionRichText?.hashCode() ?: 0)
        result = 31 * result + (forcedAspectRatio?.hashCode() ?: 0)
        result = 31 * result + (thumbnailLandscapeUrl?.hashCode() ?: 0)
        result = 31 * result + (thumbnailPortraitUrl?.hashCode() ?: 0)
        result = 31 * result + (thumbnailSquareUrl?.hashCode() ?: 0)
        result = 31 * result + (displayLimit ?: 0)
        result = 31 * result + (displayLimitType?.hashCode() ?: 0)
        result = 31 * result + _displayFormat.hashCode()
        result = 31 * result + _cardSize.hashCode()
        result = 31 * result + (logoUrl?.hashCode() ?: 0)
        result = 31 * result + (logoText?.hashCode() ?: 0)
        result = 31 * result + (titleIconUrl?.hashCode() ?: 0)
        result = 31 * result + (inlineBackgroundColor?.hashCode() ?: 0)
        result = 31 * result + (inlineBackgroundImageUrl?.hashCode() ?: 0)
        result = 31 * result + (heroBackgroundImageUrl?.hashCode() ?: 0)
        result = 31 * result + (heroBackgroundVideoHash?.hashCode() ?: 0)
        result = 31 * result + (hiddenOnTv?.hashCode() ?: 0)
        result = 31 * result + (fullBleed?.hashCode() ?: 0)
        result = 31 * result + (cardThemeId?.hashCode() ?: 0)
        result = 31 * result + (showItemTitles?.hashCode() ?: 0)
        result = 31 * result + _textJustification.hashCode()
        result = 31 * result + _justification.hashCode()
        return result
    }

    @Module
    @InstallIn(SingletonComponent::class)
    object EntityModule {
        @Provides
        @IntoSet
        fun provideEntity(): KClass<out TypedRealmObject> = DisplaySettingsEntity::class
    }
}
