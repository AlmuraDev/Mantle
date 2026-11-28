package slimeknights.mantle.command.client;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import org.apache.commons.lang3.text.WordUtils;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.command.GeneratePackHelper;
import slimeknights.mantle.command.MantleCommand;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

/** A command for different book operations, currently open and export_images */
public class BookCommand {
  private static final String BOOK_NOT_FOUND = "command.mantle.book_test.not_found";

  private static final String EXPORT_SUCCESS = "command.mantle.book.export.success";
  private static final String EXPORT_SUCCESS_HTML = "command.mantle.book.export.html.success";
  private static final String EXPORT_FAIL_IO = "command.mantle.book.export.error_io";
  private static final String EXPORT_IMAGES_UNSUPPORTED = "command.mantle.book.export.images_unsupported";

  /** Failure related to a directory creation */
  private static final SimpleCommandExceptionType EXPORT_FAIL = new SimpleCommandExceptionType(Component.translatable("command.mantle.book.export.error_generic"));
  private static final DynamicCommandExceptionType IO_FAILURE = new DynamicCommandExceptionType(directory -> Component.translatableEscape(EXPORT_FAIL_IO, directory));

  private static final String DEFAULT_BOOK_VERSION = "21";
  private static final String VERSION_FULL = "1.21";
  private static final int DEFAULT_SCALE = 2;

  /**
   * Registers this sub command with the root command
   * @param subCommand  Command builder
   */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(source -> source.permissions().hasPermission(MantleCommand.PERMISSION_GAME_COMMANDS) && source.getEntity() instanceof AbstractClientPlayer)
      .then(Commands.literal("open")
        .then(Commands.argument("id", IdentifierArgument.id()).suggests(MantleClientCommand.REGISTERED_BOOKS)
          .executes(BookCommand::openBook)))

      .then(Commands.literal("export_images")
        // mantle book export_images <domain> [version]
        .then(Commands.argument("domain", StringArgumentType.word()).suggests(MantleClientCommand.REGISTERED_BOOK_DOMAINS)
          .then(Commands.argument("scale", IntegerArgumentType.integer(1, 16))
            .executes(context -> exportDomainImages(context, IntegerArgumentType.getInteger(context, "scale"))))
          .executes(context -> exportDomainImages(context, DEFAULT_SCALE)))
        // mantle book export_images <domain> [version]
        .then(Commands.argument("id", IdentifierArgument.id()).suggests(MantleClientCommand.REGISTERED_BOOKS)
          .then(Commands.argument("scale", IntegerArgumentType.integer(1, 16))
            .executes(context -> exportImages(context, IntegerArgumentType.getInteger(context, "scale"))))
          .executes(context -> exportImages(context, DEFAULT_SCALE))))

      .then(Commands.literal("export_html")
        // mantle book export_html <domain> [version]
        .then(Commands.argument("domain", StringArgumentType.word()).suggests(MantleClientCommand.REGISTERED_BOOK_DOMAINS)
          .then(Commands.argument("version", StringArgumentType.word())
            .executes(context -> exportDomainHtml(context, StringArgumentType.getString(context, "version"))))
          .executes(context -> exportDomainHtml(context, DEFAULT_BOOK_VERSION)))
        // mantle book export_html <id> [version]
        .then(Commands.argument("id", IdentifierArgument.id()).suggests(MantleClientCommand.REGISTERED_BOOKS)
          .then(Commands.argument("book_key", StringArgumentType.word())
            .executes(context -> exportHTML(context, StringArgumentType.getString(context, "book_key"))))
          .executes(context -> exportHTML(context, ""))));
  }

  /**
   * Opens the specified book
   * @param context  Command context
   * @return  Integer return
   */
  private static int openBook(CommandContext<CommandSourceStack> context) {
    Identifier book = IdentifierArgument.getId(context, "id");

    BookData bookData = BookLoader.getBook(book);
    if(bookData != null) {
      // Delay execution to ensure chat window is closed
      Minecraft minecraft = Minecraft.getInstance();
      minecraft.schedule(minecraft.wrapRunnable(() ->
        bookData.openGui(Component.literal("Book"), "", null, null)
      ));
    } else {
      bookNotFound(book);
      return 1;
    }

    return 0;
  }

  /**
   * Renders all images in the book to files
   * @param context  Command context
   * @return  Integer return
   */
  private static int exportImages(CommandContext<CommandSourceStack> context, int scale) throws CommandSyntaxException {
    Identifier book = IdentifierArgument.getId(context, "id");
    return doExport(book, scale, false, DEFAULT_BOOK_VERSION);
  }

  /**
   * Renders all images in the books in the given domain to files
   * @param context  Command context
   * @return  Integer return
   */
  private static int exportDomainImages(CommandContext<CommandSourceStack> context, int scale) throws CommandSyntaxException {
    String domain = StringArgumentType.getString(context, "domain");
    for (Identifier book : BookLoader.getAllBooks()) {
      if (domain.equals(book.getNamespace())) {
        int code = doExport(book, scale, false, DEFAULT_BOOK_VERSION);
        if (code != 0) return code;
      }
    }
    return 0;
  }

  /**
   * Exports all pages in the book to HTML and png
   * @param context Command context
   * @return Integer return
   */
  private static int exportHTML(CommandContext<CommandSourceStack> context, String bookKey) throws CommandSyntaxException {
    Identifier book = IdentifierArgument.getId(context, "id");
    // if not specified, use book ID as the book key
    if (bookKey.isEmpty()) {
      bookKey = book.getPath() + '_' + DEFAULT_BOOK_VERSION;
    }
    return doExport(book, 2, true, bookKey);
  }

  /**
   * Exports all pages in all books to HTML and png
   * @param context Command context
   * @return Integer return
   */
  private static int exportDomainHtml(CommandContext<CommandSourceStack> context, String version) throws CommandSyntaxException {
    String domain = StringArgumentType.getString(context, "domain");
    for (Identifier book : BookLoader.getAllBooks()) {
      if (domain.equals(book.getNamespace())) {
        int code = doExport(book, 2, true, book.getPath() + '_' + version);
        if (code != 0) return code;
      }
    }
    return 0;
  }

  /**
   * Renders all images in the book to files
   * @param book  Book to export
   * @param scale  Scale to export at
   * @param html  Include HTML
   * @param bookKey  Key of the book to use when exporting it in the header.
   * @return  Integer return
   */
  private static int doExport(Identifier book, int scale, boolean html, String bookKey) throws CommandSyntaxException {
    BookData bookData = BookLoader.getBook(book);

    Path gameDirectory = Minecraft.getInstance().gameDirectory.toPath();
    // html goes in root folder
    Path htmlDir = html ? Paths.get(gameDirectory.toString(), "mantle_book", book.getNamespace(), book.getPath().replace('_', '-')) : null;
    if (bookData != null) {
      // TODO 26.3: page images used to be rendered into an offscreen render target. GUI rendering now always goes through the GUI renderer
      // into the main render target at the window GUI scale, so rendering pages to images needs a frame by frame capture of the main target.
      // Until that is implemented, only the HTML is exported.
      if (htmlDir == null) {
        sendMessage(Component.translatableWithFallback(EXPORT_IMAGES_UNSUPPORTED, "Exporting book images is not supported in this version").withStyle(ChatFormatting.RED));
        return 1;
      }
      // ensure outputs exist
      if (!htmlDir.toFile().mkdirs() && !htmlDir.toFile().exists()) {
        throw IO_FAILURE.create(htmlDir);
      }

      int width = BookScreen.PAGE_WIDTH_UNSCALED * 2 * scale;
      int height = BookScreen.PAGE_HEIGHT_UNSCALED * scale;

      bookData.load();
      BookScreen screen = new BookScreen(Component.literal("Book"), bookData, "", null, null);
      screen.init(width / scale, height / scale);
      screen.drawArrows = false;
      screen.mouseInput = false;
      screen.drawText = false;
      screen.enableAnimations = false;

      // title goes export title -> regular title -> path
      String exportTitle = bookData.appearance.exportTitle;
      if (exportTitle.isEmpty()) {
        exportTitle = bookData.appearance.title;
        if (exportTitle.isEmpty()) {
          exportTitle = WordUtils.capitalize(book.getPath().replace('_', ' '));
        }
      }

      // fetch mod display name if possible
      ModContainer mod = ModList.get().getModContainerById(book.getNamespace()).orElse(null);
      String modName = mod == null ? book.getNamespace() : mod.getModInfo().getDisplayName();

      do {
        screen.tick();
        int page = screen.getPage_();
        File file = Paths.get(htmlDir.toString(), page < 0 ? "index.html" : "page-" + page + ".html").toFile();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
          writer.write(page < 0 ? screen.coverToHtml(bookKey, exportTitle, VERSION_FULL, modName) : screen.pageToHtml(bookKey, exportTitle, VERSION_FULL, modName));
        } catch (IOException e) {
          Mantle.logger.error("Failed to export HTML", e);
          throw EXPORT_FAIL.create();
        }
      } while (screen.nextPage());

      // add gallery page
      File file = Paths.get(htmlDir.toString(), "gallery.html").toFile();
      try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
        writer.write(galleryHtml(bookKey, exportTitle, modName));
      } catch (IOException e) {
        Mantle.logger.error("Failed to export HTML", e);
        throw EXPORT_FAIL.create();
      }
    } else {
      bookNotFound(book);
      return 1;
    }

    sendMessage(Component.translatable(EXPORT_SUCCESS, GeneratePackHelper.getOutputComponent(htmlDir)));
    return 0;
  }


  /** Creates the gallery HTML page */
  private static String galleryHtml(String bookName, String title, String mod) {
    return "---\n" +
      "layout: book-gallery\n" +
      "title: " + title + " (" + VERSION_FULL + ") - Gallery" + '\n' +
      "breadcrumb: Gallery\n" +
      "description: Gallery of all pages for " + title + " from " + mod + " in Minecraft " + VERSION_FULL + ".\n" +
      "book: " + bookName + '\n' +
      "link_prefix: ../\n" +
      "link_suffix: /gallery\n" +
      "---\n\n";
  }

  /** Sends a message to the player */
  private static void sendMessage(Component message) {
    Player player = Minecraft.getInstance().player;
    if (player != null) {
      player.sendSystemMessage(message);
    }
  }

  public static void bookNotFound(Identifier book) {
    sendMessage(Component.translatableEscape(BOOK_NOT_FOUND, book).withStyle(ChatFormatting.RED));
  }
}
