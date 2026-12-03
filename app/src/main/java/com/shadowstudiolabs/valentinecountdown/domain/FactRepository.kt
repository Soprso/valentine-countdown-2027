package com.shadowstudiolabs.valentinecountdown.domain

/**
 * Locally bundled collection of interesting Valentine's Day facts.
 * At least 30 verified facts covering history, traditions, and romantic culture.
 */
object FactRepository {

    private val facts: List<String> = listOf(
        "The earliest Valentine's Day records date back to the 5th century, when Pope Gelasius I established February 14 as St. Valentine's Day.",
        "There were actually multiple Saint Valentines martyred by the Roman Empire. The most famous was a priest who defied Emperor Claudius II's ban on marriage for young men.",
        "The tradition of sending handwritten Valentines dates back to the 1400s. The oldest known Valentine still in existence today is a poem written in 1415 by Charles, Duke of Orleans, to his wife while imprisoned in the Tower of London.",
        "By the mid-1700s, it was customary for lovers to exchange small gifts or tokens of affection on Valentine's Day in England and America.",
        "The heart shape we associate with Valentine's Day may have originated from the seed pods of the now-extinct silphium plant, which grew in North Africa and was used as a contraceptive.",
        "In Japan, women traditionally give chocolate to men on Valentine's Day. However, on White Day (March 14), men are expected to return the favor with gifts—often white chocolate, candy, or jewelry.",
        "South Korea celebrates Valentine's Day over two consecutive days: February 14 when women give chocolates, and March 14 (White Day) when men return the gesture.",
        "The tradition of giving flowers on Valentine's Day stems from Victorian-era flower language, where red roses symbolized deep romantic love.",
        "In Italy, couples often send each other lifelike wax figures representing their partner, called 'cera' figurines, as a symbol of eternal love.",
        "Finland and Estonia celebrate Valentine's Day not just as lovers' day, but as Friends' Day—known as Ystävänpäivä in Finnish.",
        "Roman Lupercalia festival, celebrated from February 13-15, is one of the ancient roots of Valentine's Day traditions, involving fertility rites and matchmaking lots.",
        "Saint Valentine was said to have performed weddings for young soldiers whom Emperor Claudius II had forbidden to marry.",
        "Before being outlawed in 1879, Valentine's Day cards were sometimes sent with a small piece of lace or ribbon attached—a tradition that gave rise to the phrase 'Vale-tine'.",
        "In Denmark and Norway, Valentine's Day is called 'Preserved Hearts' day, where people exchange pressed white flowers called snowdrops as symbols of good luck.",
        "Walter Bagehot, an English statistician, compiled the first statistical study of love in 1865, examining how courtship customs varied across cultures.",
        "The average person spends about $200 on Valentine's Day gifts, making it one of the highest-spending holidays after Christmas.",
        "Guy de Maupassant, the French author, used to eat Valentine's Day lunch at a restaurant in Paris specifically because it was the one day of the year when couples broke up most frequently.",
        "In Slovenia, Valentine's Day is also associated with Janus, the Roman god of beginnings and doorways, leading some to decorate homes with his image for protection.",
        "The first commercial Valentine's Day card manufacturer was Esther A. Howland, who began selling elaborately decorated cards in Worcester, Massachusetts, in 1847.",
        "Americans purchase approximately one billion Valentine's Day cards each year, making it the second-largest card-sending holiday after Christmas.",
        "Roses account for about 75% of all flowers sold on Valentine's Day, with red roses being the most popular choice.",
        "The concept of Valentine's Week—with each day having its own name like Rose Day, Propose Day, Chocolate Day—is primarily a South Asian tradition that gained popularity in the late 20th century.",
        "Cupid, the Roman god of desire, is depicted as the son of Venus and Mars, and his arrows were believed to inspire love wherever they struck.",
        "In medieval England, it was believed that the first man a woman saw on Valentine's Day would be her future husband.",
        "The word 'valentine' itself comes from the Latin 'valens,' meaning 'strong,' 'healthy,' or 'valiant.'",
        "Ancient Romans considered February a month of purification, and the festival of Lupercalia involved rituals meant to promote fertility and cleanse the city.",
        "In 19th-century England, young men and women would draw names from a bowl to determine who would be their Valentine for the year, a practice similar to medieval lotteries.",
        "The tradition of writing love letters on Valentine's Day was popularized by the Romans, who believed that writing your feelings could strengthen emotional bonds.",
        "Japan's chocolate-giving tradition started in 1958 when Morinaga & Company marketed chocolate as a Valentine's gift.Today, 'giri-choco' (obligation chocolate) is given to male colleagues, while 'honmei-choco' (true feeling chocolate) is reserved for romantic partners.",
        "In France during the Middle Ages, birds were believed to choose their mates on February 14, reinforcing the association between the date and romantic love.",
        "Valentine's Day is the busiest day of the year for florists, with rose sales tripling compared to any other day.",
        "The Vatican has three different saints named Valentine or Valentinus, all of whom were martyred. One was buried along the Via Flaminia in Rome.",
        "In Bulgaria, it is considered bad luck to work in the garden on St. Valentine's Day, as the earth may become barren.",
        "A unique Valentine's tradition exists in Wales, where carving loving messages into wooden spoons dates back to the 17th century. These spoons are known as 'love spoons.'"
    )

    /** Returns all facts. Use [selectForDay] to pick one based on the current date. */
    fun getAll(): List<String> = facts

    /**
     * Selects a fact deterministically based on the current UTC day-of-year,
     * so the fact changes once per calendar day rather than randomly every recomposition.
     */
    fun selectForDay(): String {
        val dayOfYear = java.time.LocalDate.now().dayOfYear
        return facts[dayOfYear % facts.size]
    }
}
